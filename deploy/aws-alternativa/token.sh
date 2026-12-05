#!/usr/bin/env bash
# Obtiene un JWT (access token) de Cognito para probar con curl/Postman. Uso: bash token.sh admin
set -euo pipefail
source "$HOME/barriodigital-aws.env"
U="${1:-admin}"; P="${2:-Barrio2026!}"
aws cognito-idp initiate-auth --region "$REGION" --client-id "$CLIENT_ID" --auth-flow USER_PASSWORD_AUTH \
  --auth-parameters USERNAME="$U",PASSWORD="$P" --query 'AuthenticationResult.AccessToken' --output text
