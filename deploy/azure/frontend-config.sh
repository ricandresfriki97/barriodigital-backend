#!/usr/bin/env bash
# Muestra los valores para src/environments/environment.ts del frontend y el token de despliegue de la Static Web App.
set -euo pipefail
source "$HOME/barriodigital-azure.env"
cat <<TS
  apiBaseUrl: '$API_URL',
  auth: {
    authority: 'https://$TENANT_SUB.ciamlogin.com/$TENANT/v2.0',
    clientId: '$CLIENT',
    scope: 'openid profile offline_access api://$CLIENT/BarrioDigital.Access',
    cognitoDomain: '',
  },
TS
echo
echo "Token de despliegue de la Static Web App (para publicar el frontend):"
az staticwebapp secrets list -n "$SWA_NAME" -g "$RG" --query properties.apiKey -o tsv
