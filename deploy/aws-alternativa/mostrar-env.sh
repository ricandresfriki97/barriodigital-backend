#!/usr/bin/env bash
# Muestra el .env que va en la EC2, armado con los datos de los pasos 1 y 2.
set -euo pipefail
source "$HOME/barriodigital-aws.env"
cat <<ENV
RABBITMQ_USER=barrio
RABBITMQ_PASSWORD=Rb$(echo "$DB_PASS" | sha256sum | cut -c1-16)
RABBITMQ_ERLANG_COOKIE=$(echo "cookie$DB_PASS" | sha256sum | cut -c1-40)
DB_USER=barriodigital
DB_PASSWORD=$DB_PASS
DB_URL=jdbc:postgresql://$DB_HOST:5432/barriodigital
KAFKA_UI_USER=admin
KAFKA_UI_PASSWORD=barrio123
JWT_ISSUER_URI=$ISSUER
JWT_AUDIENCES=$CLIENT_ID
JWT_ROLES_CLAIM=cognito:groups
CORS_ALLOWED_ORIGINS=http://localhost:4200,$FRONT_URL
DEMO_MODE=false
ENV
