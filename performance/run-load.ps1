# Corre o plano JMeter (performance/studymatch-baseline.jmx) em modo CLI no Windows e gera o relatório HTML.
# Serve para a carga da S3-32 e também para repetir a baseline na mesma máquina (-Threads 1 -RampUp 1).
#
# Antes de correr:
#   1. o backend tem de estar a correr com o perfil demo (ver o README, passo 8);
#   2. o JMeter tem de estar instalado (o .zip da Apache, pasta bin\jmeter.bat).
#
# Uso, a partir da raiz do projeto (PowerShell):
#   .\performance\run-load.ps1                                   # carga: 50 utilizadores, ramp-up 30 s, 20 iterações
#   .\performance\run-load.ps1 -Name baseline-local -Threads 1 -RampUp 1 -Loops 20   # baseline nesta máquina
#   .\performance\run-load.ps1 -Jmeter "C:\jmeter\apache-jmeter-5.6.3\bin\jmeter.bat"   # se não estiver no PATH
param(
    [string]$Name = 'load',
    [int]$Threads = 50,
    [int]$RampUp = 30,
    [int]$Loops = 20,
    [string]$Jmeter = 'jmeter',
    [string]$BackendHost = 'localhost',
    [int]$Port = 8080
)
$ErrorActionPreference = 'Stop'

# trabalha sempre na pasta performance, venha o comando de onde vier
Set-Location $PSScriptRoot

# 1. gera a lista de ids dos estudantes demo (DEMO001, DEMO002, ...) a partir da API,
#    porque os ids dependem da base de dados; vai para um ficheiro temporário para não alterar o student-ids.csv do Git
$auth = [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes('demo.sa:StudyMatchDemo1'))
$headers = @{ Authorization = "Basic $auth" }
try {
    $students = Invoke-RestMethod -Uri "http://${BackendHost}:$Port/api/students" -Headers $headers
} catch {
    Write-Error "Não consegui obter os estudantes. O backend está a correr com o perfil demo? $_"
}
$ids = @($students | Where-Object { $_.number -like 'DEMO*' } | ForEach-Object { $_.id })
if ($ids.Count -eq 0) {
    Write-Error 'Não foram encontrados estudantes demo. O backend está a correr com o perfil demo?'
}
$idsFile = Join-Path $env:TEMP "studymatch-ids-$Name.csv"
Set-Content -Path $idsFile -Value $ids -Encoding ASCII
Write-Host "Ids dos estudantes demo: $($ids.Count)"

# 2. apaga os resultados anteriores com o mesmo nome (o JMeter recusa uma pasta de relatório que já exista)
$jtl = "results\$Name.jtl"
$report = "results\report-$Name"
$stats = "results\statistics-$Name.json"
$zip = "results\report-$Name.zip"
Remove-Item -Recurse -Force -ErrorAction SilentlyContinue $jtl, $report, $stats, $zip
New-Item -ItemType Directory -Force -Path results | Out-Null

# 3. corre o plano
#    -n modo sem interface, -t o plano, -l os resultados em bruto (.jtl), -e -o geram o relatório HTML
#    -J... são as propriedades que o plano lê (utilizadores, ramp-up, iterações, ids, servidor)
Write-Host "A correr '$Name': $Threads utilizadores, ramp-up $RampUp s, $Loops iterações por utilizador..."
& $Jmeter -n -t studymatch-baseline.jmx -l $jtl -e -o $report `
    "-Jthreads=$Threads" "-Jrampup=$RampUp" "-Jloops=$Loops" "-Jids=$idsFile" "-Jhost=$BackendHost" "-Jport=$Port"
if ($LASTEXITCODE -ne 0) { Write-Error "O JMeter terminou com o código $LASTEXITCODE." }

# 4. guarda um resumo pequeno (statistics) e o dashboard num .zip (a pasta do dashboard não vai para o Git, ver .gitignore)
Copy-Item "$report\statistics.json" $stats
Compress-Archive -Path $report -DestinationPath $zip

Write-Host "Dashboard: performance\$report\index.html (abrir no browser)"
Write-Host "Resumo: performance\$stats"
