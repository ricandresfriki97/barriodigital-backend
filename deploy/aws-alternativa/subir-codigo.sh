#!/usr/bin/env bash
# Sube el zip del backend a un bucket S3 (la EC2 lo descarga desde ahí).
# Antes: en CloudShell, Actions -> Upload file -> barriodigital-eft-backend.zip
# Uso (después de 02-rds-y-ec2.sh): bash subir-codigo.sh
set -euo pipefail
OUT="$HOME/barriodigital-aws.env"
REGION="${AWS_REGION:-us-east-1}"
ZIP="$HOME/barriodigital-eft-backend.zip"
[ -f "$ZIP" ] || { echo "No encuentro $ZIP. Súbelo con Actions -> Upload file."; exit 1; }
BUCKET="barriodigital-codigo-$(aws sts get-caller-identity --query Account --output text)"
aws s3 mb "s3://$BUCKET" --region "$REGION" 2>/dev/null || true
aws s3 cp "$ZIP" "s3://$BUCKET/barriodigital-eft-backend.zip"
grep -q '^BUCKET=' "$OUT" 2>/dev/null && sed -i "s/^BUCKET=.*/BUCKET=$BUCKET/" "$OUT" || echo "BUCKET=$BUCKET" >> "$OUT"
echo
echo "Listo. En la EC2 ejecuta:"
echo "  aws s3 cp s3://$BUCKET/barriodigital-eft-backend.zip . && unzip -o barriodigital-eft-backend.zip && cd barriodigital-eft"
