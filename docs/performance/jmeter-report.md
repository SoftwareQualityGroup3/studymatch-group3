# Desempenho: teste de carga e análise (S3-32)

Repete o plano da baseline ([S3-31](../../performance/README.md)) com vários utilizadores em simultâneo e
interpreta a diferença. Serve de evidência para a S3-36.

- **Ferramenta:** Apache JMeter 5.6.3
- **Data das medições:** 4 de dezembro de 2026
- **Alvo:** o backend em `localhost:8080`, com o perfil `demo` (23 estudantes)
- **Operação medida:** `GET /api/students/{id}/profile`, autenticada com `demo.sa` (HTTP Basic)

## 1. Carga definida

| Parâmetro | Baseline | Carga |
|---|---|---|
| Utilizadores em simultâneo | 1 | 50 |
| Ramp-up | 1 s | 10 s |
| Iterações por utilizador | 20 | 100 |
| Pedidos no total | 20 | 5000 |
| Pausas entre pedidos | nenhuma | nenhuma |

O plano é o mesmo da baseline (`performance/studymatch-baseline.jmx`): só mudam os parâmetros
`-Jthreads`, `-Jrampup` e `-Jloops`. Os ids dos estudantes vêm do dataset demo, um por iteração.

**Porque 10 s de ramp-up e 100 iterações.** Uma primeira tentativa, com 50 utilizadores, ramp-up de 30 s e
20 iterações, foi descartada: cada utilizador acabava os 20 pedidos (cerca de 1,7 s) antes de entrarem os
seguintes, e o máximo de utilizadores ativos ao mesmo tempo foi 5 (coluna `allThreads` do `.jtl`), não 50.
Com 10 s de ramp-up e 100 iterações os 50 utilizadores ficam todos ativos ao mesmo tempo; confirmou-se que o
máximo de `allThreads` na corrida usada foi **50**.

## 2. Como repetir

Com o backend a correr com o perfil `demo` ([README, passo 8](../../README.md)) e o JMeter instalado,
na raiz do projeto (PowerShell):

```powershell
.\performance\run-load.ps1 -Name baseline-local -Threads 1 -RampUp 1 -Loops 20
.\performance\run-load.ps1 -Name load -Threads 50 -RampUp 10 -Loops 100
```

Se o `jmeter` não estiver no PATH, acrescenta `-Jmeter "C:\caminho\para\jmeter.bat"`. Cada comando corre o plano
em modo CLI (`jmeter -n -t ... -l ... -e -o ...`) e guarda em `performance/results/` o `.jtl`, o
`statistics-<nome>.json` e o dashboard em `.zip`. Para confirmar que a carga foi mesmo simultânea:

```powershell
Import-Csv performance\results\load.jtl | Measure-Object -Property allThreads -Maximum
```

## 3. Resultados

**Ambiente:** Intel Core i5-10300H (4 núcleos, 8 threads), 16 GB de RAM, Windows 11 Home, OpenJDK Temurin
21.0.9, MySQL 8.0, backend com `mvnw spring-boot:run` e perfil `demo`. O JMeter, o backend e a base de dados
correm na mesma máquina.

A baseline da S3-31 foi medida noutra máquina (MacBook Air M4). Para que a comparação com a carga seja justa,
a baseline foi repetida **nesta máquina**, com o mesmo plano (coluna "Baseline (esta máquina)").

| Métrica | Baseline S3-31 (MacBook) | Baseline (esta máquina) | Carga (50 utilizadores) |
|---|---|---|---|
| Pedidos | 20 | 20 | 5000 |
| Taxa de erro | 0,00% | 0,00% | 0,00% |
| Média | 142,4 ms | 88,05 ms | 630,30 ms |
| Mediana | 141,5 ms | 84,0 ms | 604,0 ms |
| p95 | 164,35 ms | 125,65 ms | 1214,9 ms |
| Débito (throughput) | 6,99 pedidos/s | 11,27 pedidos/s | 68,79 pedidos/s |

Valores tirados de `performance/results/statistics-baseline-local.json` e `statistics-load.json`
(campos `meanResTime`, `medianResTime`, `pct2ResTime`, `throughput` e `errorPct`). Na carga, o p99 foi de
1786,75 ms e o máximo de 3243 ms.

## 4. Interpretação

### 4.1 O que mudou

Comparando a baseline desta máquina com a carga (50 vezes mais utilizadores):

| Métrica | Baseline (esta máquina) | Carga | Variação |
|---|---|---|---|
| Média | 88,05 ms | 630,30 ms | cerca de 7,2 vezes |
| Mediana | 84,0 ms | 604,0 ms | cerca de 7,2 vezes |
| p95 | 125,65 ms | 1214,9 ms | cerca de 9,7 vezes |
| Débito | 11,27 pedidos/s | 68,79 pedidos/s | cerca de 6,1 vezes |
| Erros | 0,00% | 0,00% | sem alteração |

- **Média vs. p95.** O p95 piora mais do que a média (9,7 contra 7,2 vezes). Na baseline o p95 é 1,5 vezes a
  mediana; na carga é 2,0 vezes. Há mais variação: alguns pedidos esperam bastante mais do que a maioria (o
  mais lento demorou 3243 ms, contra 127 ms na baseline).
- **Débito.** Com 50 vezes mais utilizadores o débito só cresceu 6,1 vezes, por isso o sistema não escala
  linearmente com os utilizadores. Nos resumos intermédios do JMeter, depois de todos os 50 estarem ativos, o
  débito estabilizou em cerca de 71 pedidos/s, o que indica um limite de capacidade nesta máquina.
- **Erros.** Não houve nenhum erro em 5000 pedidos: o sistema ficou mais lento, mas respondeu sempre
  corretamente.

### 4.2 Provável gargalo

O comportamento é o de um sistema **saturado**: o débito deixa de crescer, e o tempo de resposta sobe para cada
pedido esperar a sua vez. Isto é compatível com a hipótese da S3-31 (a verificação da palavra-passe com BCrypt
corre em todos os pedidos e consome CPU), mas **esta medição não a confirma**:

- Na baseline, um utilizador faz um pedido a cada 88 ms (11,27 pedidos/s). Se o custo por pedido fosse sobretudo
  CPU, com 8 threads lógicas o limite teórico seria da ordem de 90 pedidos/s; o patamar medido (cerca de 71
  pedidos/s) fica abaixo disso, o que é plausível porque o JMeter, o backend e o MySQL partilham os mesmos núcleos.
- Não se mediu o CPU durante a corrida, nem se separou o tempo gasto na autenticação do tempo gasto no cálculo do
  perfil e na base de dados. Por isso **não se pode afirmar** que o BCrypt é o gargalo; é a explicação mais
  provável, a confirmar.

### 4.3 O que isto sugere para a S3-36

Antes de escolher a melhoria, convém confirmar onde está o gargalo, por exemplo medindo o CPU durante a carga e
repetindo a mesma carga num pedido que não passe pela autenticação com palavra-passe (ou com credenciais
recusadas), para comparar. Só depois decidir entre melhorar o cálculo do perfil e o acesso à base de dados, ou o
custo da autenticação. A escolha e a implementação ficam para a S3-36.

## 5. Limitações

- O JMeter, o backend e o MySQL correm na mesma máquina e partilham os mesmos 4 núcleos, sem rede real nem HTTPS:
  parte da lentidão sob carga pode ser o próprio JMeter a competir pelo CPU.
- O CPU não foi medido durante a corrida, por isso o gargalo é uma hipótese compatível com os dados e não uma
  conclusão.
- Não há pausas entre pedidos (cada utilizador pede logo a seguir ao anterior), o que é mais agressivo do que o uso
  real.
- O dataset é pequeno (23 estudantes, poucos dados por perfil) e só se mediu um endpoint e um utilizador do
  sistema (`demo.sa`).
- Cada configuração foi corrida uma vez: os valores mudam de corrida para corrida e de máquina para máquina; para
  comparar, repetir sempre no mesmo ambiente.
- Uma primeira tentativa de carga foi descartada por não ter concorrência real (secção 1), pelo que convém
  verificar sempre o máximo de `allThreads` no `.jtl`.

## 6. Ficheiros

| Ficheiro | O que é |
|---|---|
| `performance/studymatch-baseline.jmx` | o plano de teste (baseline e carga, conforme os parâmetros) |
| `performance/run-load.ps1` | corre o plano no Windows e gera o relatório |
| `performance/results/baseline-local.jtl`, `load.jtl` | resultados em bruto |
| `performance/results/statistics-baseline-local.json`, `statistics-load.json` | resumo de cada corrida |
| `performance/results/report-baseline-local.zip`, `report-load.zip` | dashboards HTML (abrir `index.html` depois de extrair) |
