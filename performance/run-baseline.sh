#!/bin/sh
# Corre o teste de desempenho de base da S3-31 (modo CLI) e gera o relatório HTML.
#
# Antes de correr:
#   1. o backend tem de estar a correr com o perfil demo (ver o README, passo 8);
#   2. o JMeter tem de estar instalado (brew install jmeter, ou o .zip da Apache).
#
# Uso, a partir da raiz do projeto:
#   sh performance/run-baseline.sh
# Se o jmeter não estiver no PATH, indica o caminho:
#   JMETER=~/jmeter/apache-jmeter-5.6.3/bin/jmeter sh performance/run-baseline.sh
set -e

# trabalha sempre na pasta performance, venha o comando de onde vier
cd "$(dirname "$0")"

BASE_URL="${BASE_URL:-http://localhost:8080}"
# comando do JMeter (por omissão o que está no PATH)
JMETER="${JMETER:-jmeter}"

# 1. gera a lista de ids dos estudantes demo (DEMO001, DEMO002, ...) a partir da API,
#    porque os ids dependem da base de dados (numa base nova são 1 a 23)
#    o -f faz o curl falhar se o backend estiver desligado ou recusar o login
curl -sf -u demo.sa:StudyMatchDemo1 "$BASE_URL/api/students" \
  | python3 -c "import sys, json; print('\n'.join(str(s['id']) for s in json.load(sys.stdin) if s['number'].startswith('DEMO')))" \
  > student-ids.csv

if [ ! -s student-ids.csv ]; then
  echo "Não foram encontrados estudantes demo. O backend está a correr com o perfil demo?" >&2
  exit 1
fi
echo "Ids dos estudantes demo: $(wc -l < student-ids.csv | tr -d ' ')"

# 2. apaga os resultados da corrida anterior (o JMeter recusa uma pasta de relatório que já exista)
rm -rf results/baseline.jtl results/report-baseline results/report-baseline.zip results/statistics.json
mkdir -p results

# 3. corre o plano: 1 utilizador, 20 iterações
#    -n modo sem interface, -t o plano, -l os resultados em bruto (.jtl),
#    -e -o geram o relatório HTML na pasta indicada
"$JMETER" -n -t studymatch-baseline.jmx -l results/baseline.jtl -e -o results/report-baseline

# 4. guarda um resumo pequeno (statistics.json) e o dashboard num .zip
#    a pasta do dashboard tem mais de 100 ficheiros de JavaScript e CSS gerados e não vai para o Git
#    (ver .gitignore): o SonarCloud analisaria esse código e falharia na duplicação
cp results/report-baseline/statistics.json results/statistics.json
(cd results && zip -qr report-baseline.zip report-baseline)

echo "Dashboard: performance/results/report-baseline/index.html (abrir no browser)"
echo "Resumo: performance/results/statistics.json"
