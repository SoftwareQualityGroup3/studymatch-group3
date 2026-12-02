#!/bin/sh
# Scan passivo (baseline) do OWASP ZAP ao frontend compilado (S3-37).
#
# Pré-requisitos:
#   - Docker aberto
#   - o frontend compilado e a ser servido, na pasta frontend:
#       npm run build
#       npm run preview -- --host --port 4173
#
# Uso, na raiz do projeto:   sh docs/security/zap/run-zap-frontend.sh antes
#                            sh docs/security/zap/run-zap-frontend.sh depois
set -eu

ETIQUETA="${1:?Indique a etiqueta do relatório: antes ou depois}"

cd "$(dirname "$0")"
mkdir -p out

# o contentor chega ao frontend deste computador por host.docker.internal
docker run --rm -v "$PWD:/zap/wrk:rw" \
  ghcr.io/zaproxy/zaproxy:stable zap-baseline.py \
  -t http://host.docker.internal:4173 \
  -r "out/zap-frontend-$ETIQUETA.html" -J "out/zap-frontend-$ETIQUETA.json" -w "out/zap-frontend-$ETIQUETA.md" -I

echo "Relatórios em docs/security/zap/out/zap-frontend-$ETIQUETA.*"
