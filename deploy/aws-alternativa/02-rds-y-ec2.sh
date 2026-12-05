#!/usr/bin/env bash
# PASO 2 · Base de datos cloud (Amazon RDS PostgreSQL) + servidor del backend (EC2 con Docker)
# Ejecutar en AWS CloudShell:   bash 02-rds-y-ec2.sh <TU IP pública>    (la ves en https://api.ipify.org desde tu PC)
set -euo pipefail
MYIP="${1:?Uso: bash 02-rds-y-ec2.sh <tu IP pública, ej. 190.22.33.44>}"
OUT="$HOME/barriodigital-aws.env"
source "$OUT"
DB_PASS="${DB_PASS:-Db$(openssl rand -hex 8)}"

VPC=$(aws ec2 describe-vpcs --region "$REGION" --filters Name=isDefault,Values=true --query 'Vpcs[0].VpcId' --output text)

echo "== Security group del backend (EC2) =="
SG_EC2=$(aws ec2 create-security-group --region "$REGION" --group-name barriodigital-backend \
  --description "BarrioDigital backend" --vpc-id "$VPC" --query GroupId --output text)
# 8090 = BFF: lo llama API Gateway (desde internet). El BFF igual valida el JWT.
aws ec2 authorize-security-group-ingress --region "$REGION" --group-id "$SG_EC2" --protocol tcp --port 8090 --cidr 0.0.0.0/0 >/dev/null
# Paneles de administración y SSH: SOLO desde tu IP
for P in 22 8080 8083 8084 8086 15672 15673; do
  aws ec2 authorize-security-group-ingress --region "$REGION" --group-id "$SG_EC2" --protocol tcp --port $P --cidr "$MYIP/32" >/dev/null
done
# SSH desde "EC2 Instance Connect" (botón Connect de la consola), rango oficial de us-east-1
aws ec2 authorize-security-group-ingress --region "$REGION" --group-id "$SG_EC2" --protocol tcp --port 22 --cidr 18.206.107.24/29 >/dev/null || true

echo "== Security group de la base de datos (solo acepta a la EC2) =="
SG_DB=$(aws ec2 create-security-group --region "$REGION" --group-name barriodigital-db \
  --description "BarrioDigital RDS" --vpc-id "$VPC" --query GroupId --output text)
aws ec2 authorize-security-group-ingress --region "$REGION" --group-id "$SG_DB" --protocol tcp --port 5432 --source-group "$SG_EC2" >/dev/null

echo "== RDS PostgreSQL (tarda 5-10 minutos) =="
aws rds create-db-instance --region "$REGION" --db-instance-identifier barriodigital-db \
  --engine postgres --db-instance-class db.t3.micro --allocated-storage 20 \
  --master-username barriodigital --master-user-password "$DB_PASS" --db-name barriodigital \
  --vpc-security-group-ids "$SG_DB" --no-publicly-accessible --backup-retention-period 0 --no-multi-az >/dev/null

echo "== EC2 t3.large con Docker (Amazon Linux 2023) =="
AMI=$(aws ssm get-parameter --region "$REGION" --name /aws/service/ami-amazon-linux-latest/al2023-ami-kernel-default-x86_64 --query Parameter.Value --output text 2>/dev/null || \
      aws ec2 describe-images --region "$REGION" --owners amazon --filters 'Name=name,Values=al2023-ami-2023*-x86_64' 'Name=state,Values=available' \
        --query 'sort_by(Images,&CreationDate)[-1].ImageId' --output text)
cat > /tmp/userdata.sh <<'UD'
#!/bin/bash
dnf install -y docker git unzip
systemctl enable --now docker
usermod -aG docker ec2-user
mkdir -p /usr/local/lib/docker/cli-plugins
curl -sSL "https://github.com/docker/compose/releases/download/v2.29.7/docker-compose-linux-x86_64" -o /usr/local/lib/docker/cli-plugins/docker-compose
chmod +x /usr/local/lib/docker/cli-plugins/docker-compose
curl -sSL "https://github.com/docker/buildx/releases/download/v0.17.1/buildx-v0.17.1.linux-amd64" -o /usr/local/lib/docker/cli-plugins/docker-buildx
chmod +x /usr/local/lib/docker/cli-plugins/docker-buildx
# 4 GB de swap: Kafka + RabbitMQ + 7 microservicios en 8 GB de RAM
fallocate -l 4G /swapfile && chmod 600 /swapfile && mkswap /swapfile && swapon /swapfile && echo '/swapfile none swap sw 0 0' >> /etc/fstab
UD
INSTANCE=$(aws ec2 run-instances --region "$REGION" --image-id "$AMI" --instance-type t3.large \
  --key-name vockey --security-group-ids "$SG_EC2" --iam-instance-profile Name=LabInstanceProfile \
  --block-device-mappings 'DeviceName=/dev/xvda,Ebs={VolumeSize=30,VolumeType=gp3}' \
  --user-data file:///tmp/userdata.sh \
  --tag-specifications 'ResourceType=instance,Tags=[{Key=Name,Value=barriodigital-backend}]' \
  --query 'Instances[0].InstanceId' --output text)
echo "Esperando que la EC2 arranque..."
aws ec2 wait instance-running --region "$REGION" --instance-ids "$INSTANCE"
EC2_DNS=$(aws ec2 describe-instances --region "$REGION" --instance-ids "$INSTANCE" --query 'Reservations[0].Instances[0].PublicDnsName' --output text)

echo "Esperando que RDS esté disponible (5-10 min)..."
aws rds wait db-instance-available --region "$REGION" --db-instance-identifier barriodigital-db
DB_HOST=$(aws rds describe-db-instances --region "$REGION" --db-instance-identifier barriodigital-db --query 'DBInstances[0].Endpoint.Address' --output text)

cat >> "$OUT" <<VARS
INSTANCE=$INSTANCE
EC2_DNS=$EC2_DNS
DB_HOST=$DB_HOST
DB_PASS=$DB_PASS
VARS
echo
echo "================ LISTO: RDS + EC2 ================"
echo "EC2:  $EC2_DNS   (conéctate con: EC2 > Instances > barriodigital-backend > Connect)"
echo "RDS:  $DB_HOST"
echo
echo "Pega esto como archivo .env en la EC2 (paso 3 de la guía):"
echo "----------------------------------------------------------------"
bash "$(dirname "$0")/mostrar-env.sh"
