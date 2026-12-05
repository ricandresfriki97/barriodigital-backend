#!/usr/bin/env bash
# Muestra los valores para src/environments/environment.ts del frontend.
set -euo pipefail
source "$HOME/barriodigital-aws.env"
cat <<TS
  apiBaseUrl: '$API_URL',
  auth: {
    authority: '$ISSUER',
    clientId: '$CLIENT_ID',
    cognitoDomain: '$COGNITO_DOMAIN',
    scope: 'openid email profile',
  },
TS
