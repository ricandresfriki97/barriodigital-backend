#!/usr/bin/env bash
# PASO 1 · IDaaS: Amazon Cognito (User Pool + login OAuth 2.0/OIDC + grupos/roles + usuarios de prueba)
# Ejecutar en AWS CloudShell (us-east-1):   bash 01-cognito.sh https://staging.XXXX.amplifyapp.com
set -euo pipefail
FRONT_URL="${1:?Uso: bash 01-cognito.sh <URL del frontend en Amplify, sin / al final>}"
FRONT_URL="${FRONT_URL%/}"
REGION="${AWS_REGION:-us-east-1}"
OUT="$HOME/barriodigital-aws.env"
PASS="${USER_PASSWORD:-Barrio2026!}"        # clave de los 3 usuarios de prueba

echo "== Creando User Pool =="
POOL_ID=$(aws cognito-idp create-user-pool --region "$REGION" --pool-name barriodigital-usuarios \
  --policies 'PasswordPolicy={MinimumLength=8,RequireUppercase=true,RequireLowercase=true,RequireNumbers=true,RequireSymbols=false}' \
  --auto-verified-attributes email \
  --query 'UserPool.Id' --output text)
echo "User Pool: $POOL_ID"

echo "== Dominio del login (Hosted UI) =="
PREFIX="barriodigital-$RANDOM$RANDOM"
aws cognito-idp create-user-pool-domain --region "$REGION" --user-pool-id "$POOL_ID" --domain "$PREFIX" >/dev/null
DOMAIN="https://$PREFIX.auth.$REGION.amazoncognito.com"

echo "== App client (SPA pública, sin secret, Authorization Code + PKCE) =="
CLIENT_ID=$(aws cognito-idp create-user-pool-client --region "$REGION" --user-pool-id "$POOL_ID" \
  --client-name barriodigital-spa --no-generate-secret \
  --allowed-o-auth-flows-user-pool-client --allowed-o-auth-flows code \
  --allowed-o-auth-scopes openid email profile \
  --supported-identity-providers COGNITO \
  --callback-urls "$FRONT_URL/callback" "http://localhost:4200/callback" \
  --logout-urls "$FRONT_URL/login" "http://localhost:4200/login" \
  --explicit-auth-flows ALLOW_USER_SRP_AUTH ALLOW_USER_PASSWORD_AUTH ALLOW_REFRESH_TOKEN_AUTH \
  --access-token-validity 60 --id-token-validity 60 --token-validity-units 'AccessToken=minutes,IdToken=minutes' \
  --query 'UserPoolClient.ClientId' --output text)

echo "== Grupos = roles de la aplicación =="
for G in ADMIN FUNCIONARIO VECINO; do
  aws cognito-idp create-group --region "$REGION" --user-pool-id "$POOL_ID" --group-name "$G" \
    --description "Rol $G de BarrioDigital" >/dev/null
done

echo "== Usuarios de prueba (uno por rol) =="
for U in admin funcionario vecino; do
  G=$(echo "$U" | tr '[:lower:]' '[:upper:]')
  aws cognito-idp admin-create-user --region "$REGION" --user-pool-id "$POOL_ID" --username "$U" \
    --user-attributes Name=email,Value="$U@barriodigital.test" Name=email_verified,Value=true \
    --message-action SUPPRESS >/dev/null
  aws cognito-idp admin-set-user-password --region "$REGION" --user-pool-id "$POOL_ID" --username "$U" \
    --password "$PASS" --permanent
  aws cognito-idp admin-add-user-to-group --region "$REGION" --user-pool-id "$POOL_ID" --username "$U" --group-name "$G"
done

ISSUER="https://cognito-idp.$REGION.amazonaws.com/$POOL_ID"
cat > "$OUT" <<VARS
REGION=$REGION
FRONT_URL=$FRONT_URL
POOL_ID=$POOL_ID
CLIENT_ID=$CLIENT_ID
COGNITO_DOMAIN=$DOMAIN
ISSUER=$ISSUER
VARS
echo
echo "================ LISTO: Cognito ================"
echo "Issuer (JWT_ISSUER_URI):   $ISSUER"
echo "App client (JWT_AUDIENCES): $CLIENT_ID"
echo "Dominio de login:          $DOMAIN"
echo "Usuarios: admin / funcionario / vecino   clave: $PASS"
echo "Datos guardados en $OUT"
