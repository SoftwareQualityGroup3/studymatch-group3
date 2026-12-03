#!/bin/sh
# Scan automático do OWASP ZAP contra a API do StudyMatch (S3-37).
#
# Pré-requisitos:
#   - Docker aberto
#   - o backend a correr em http://localhost:8080 (ideal: contra a base de testes, ver o relatório)
#   - as variáveis do .env carregadas neste terminal (ADMIN_USERNAME e ADMIN_PASSWORD)
#
# Uso, na raiz do projeto:   sh docs/security/zap/run-zap.sh
set -eu

: "${ADMIN_USERNAME:?Carregue o .env primeiro: set -a; source .env; set +a}"
: "${ADMIN_PASSWORD:?Carregue o .env primeiro: set -a; source .env; set +a}"

cd "$(dirname "$0")"
mkdir -p out

# o cabeçalho de login do utilizador de Serviços Académicos (HTTP Basic)
TOKEN=$(printf '%s:%s' "$ADMIN_USERNAME" "$ADMIN_PASSWORD" | base64)
API=http://localhost:8080

# dados de demonstração (fictícios), para o scan ter o que ver; se já existirem, o servidor responde 409 e segue-se
for n in 1 2; do
  curl -s -o /dev/null -X POST "$API/api/students" \
    -H "Authorization: Basic $TOKEN" -H 'Content-Type: application/json' \
    -d "{\"number\":\"9000$n\",\"name\":\"Estudante Demo $n\",\"email\":\"demo$n@example.com\",\"course\":\"Engenharia Informatica\",\"curricularYear\":2}"
done

# o contentor chega ao backend deste computador por host.docker.internal
# o scan de API faz o scan passivo e o ativo a cada endpoint do openapi.json
docker run --rm -v "$PWD:/zap/wrk:rw" \
  -e ZAP_AUTH_HEADER=Authorization \
  -e "ZAP_AUTH_HEADER_VALUE=Basic $TOKEN" \
  ghcr.io/zaproxy/zaproxy:stable zap-api-scan.py \
  -t /zap/wrk/openapi.json -f openapi -O http://host.docker.internal:8080 \
  -r out/zap-report.html -J out/zap-report.json -w out/zap-report.md -I

# o ZAP regista o login que usou (alerta "Authentication Credentials Captured"):
# apaga a palavra-passe e o token dos relatórios antes de eles irem para o Git
export ADMIN_PASSWORD TOKEN
python3 - <<'PY'
import html, json, os, pathlib
segredos = [os.environ["ADMIN_PASSWORD"], os.environ["TOKEN"]]
# o mesmo valor, como aparece escrito em HTML e em JSON
segredos += [html.escape(s) for s in segredos] + [json.dumps(s)[1:-1] for s in segredos]
for nome in ("zap-report.html", "zap-report.json", "zap-report.md"):
    ficheiro = pathlib.Path("out") / nome
    texto = ficheiro.read_text(encoding="utf-8")
    for segredo in segredos:
        if segredo:
            texto = texto.replace(segredo, "********")
    ficheiro.write_text(texto, encoding="utf-8")
PY

echo "Relatórios em docs/security/zap/out/ (sem a palavra-passe)"
