#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"

for script in 01-sin-token.sh 02-token-invalido.sh 03-token-valido-rol-autorizado.sh 04-token-valido-sin-permiso.sh; do
    echo "== $script =="
    ./"$script"
    echo
done

echo "Las pruebas 05 y 06 necesitan un TRAMITE_ID existente (creado en la prueba 03)."
echo "Corre: TRAMITE_ID=<id> TOKEN_FUNCIONARIO=<token> ./05-regla-negocio-invalida.sh"
echo "Corre: TRAMITE_ID=<id> TOKEN_FUNCIONARIO=<token> ./06-regla-negocio-valida.sh"
