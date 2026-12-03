# Desempenho: plano JMeter e baseline (S3-31)

Mede quanto tempo o backend demora a responder a um pedido, com carga mínima, para ficar
um valor de referência. Não é um teste de carga: é a **baseline**, 1 utilizador e 20 iterações.

- **Ferramenta:** Apache JMeter 5.6.3
- **Data da medição:** 3 de dezembro de 2026
- **Alvo:** o backend em `localhost:8080`, com o perfil `demo` (dataset de demonstração)

## 1. Operação escolhida e porquê

`GET /api/students/{id}/profile`

1. **É o cálculo mais pesado que um utilizador vê.** O perfil não está guardado: calcula-se no
   pedido, juntando as notas (com os pesos das unidades curriculares) e os resultados dos
   testes de nível.
2. **É muito usada.** Está no ecrã do estudante e no do docente, e a geração de grupos
   (`GroupGenerationService`) calcula o perfil de cada estudante do contexto. Se esta operação
   for lenta, tudo o que depende dela também é.
3. **Só lê dados** (GET). Pode repetir-se à vontade sem alterar a base de dados nem estragar o
   dataset de demonstração.
4. **Serviços Académicos pode pedir o perfil de qualquer estudante** (ADR-006), por isso um único
   utilizador (`demo.sa`) chega para percorrer todos os ids.

## 2. O plano (`studymatch-baseline.jmx`)

| Elemento | Configuração |
|---|---|
| HTTP Request Defaults | `localhost:8080` (muda-se com `-Jhost=` e `-Jport=`) |
| Cabeçalho de autenticação | `Authorization: Basic` com `demo.sa` (palavra-passe pública do perfil demo, README, passo 8) |
| CSV Data Set | `student-ids.csv`: um id de estudante demo por iteração, volta ao início no fim da lista |
| Thread Group | 1 utilizador, 20 iterações, sem pausas |
| HTTP Request | `GET /api/students/${studentId}/profile` |
| Response Assertions | código de resposta igual a 200; o corpo tem o campo `profiles` |

## 3. Como repetir

**Antes:** o backend a correr com o perfil `demo` ([README, passo 8](../README.md)) e o JMeter
instalado (`brew install jmeter`, ou o `.zip` da Apache). Para a medição, convém ter só o backend
a correr (sem o frontend nem outros programas pesados).

Na raiz do projeto:

```bash
sh performance/run-baseline.sh
```

Se o `jmeter` não estiver no PATH, indica o caminho:

```bash
JMETER=~/jmeter/apache-jmeter-5.6.3/bin/jmeter sh performance/run-baseline.sh
```

O script gera a lista de ids a partir da API (`student-ids.csv`, porque os ids dependem da base de
dados), corre o plano em modo CLI (`jmeter -n -t ... -l ... -e -o ...`) e guarda os resultados em
`performance/results/`.

## 4. Resultado da baseline

**Ambiente:** MacBook Air com Apple M4, macOS 26.5.2; backend em Java 27 (OpenJDK); MySQL 8.0.43
local; o JMeter, o backend e a base de dados na mesma máquina; 23 estudantes demo.

| Métrica | Valor |
|---|---|
| Pedidos | 20 |
| Erros | 0 (0,00%) |
| Média | 142,4 ms |
| Mediana | 141,5 ms |
| Mínimo | 136 ms |
| Máximo | 165 ms |
| p90 | 151,3 ms |
| **p95** | **164,35 ms** |
| Débito (throughput) | 6,99 pedidos/s |

Com apenas 20 pedidos, o p95 e o p99 ficam muito perto do máximo: não são valores estatisticamente
sólidos, servem só de referência.

## 5. O que os números dizem

O tempo é quase constante (136 a 165 ms) e **quase todo é autenticação, não o cálculo do perfil**.
Para o confirmar, mediram-se à parte, com `curl` e 8 pedidos cada:

| Pedido | Tempo médio |
|---|---|
| Perfil com login correto | 145 ms |
| Perfil com palavra-passe errada (recusado, 401) | 137 ms |
| Perfil sem credenciais (recusado, 401) | 4 ms |
| `GET /api/health` (público) | 4 ms |

Uma palavra-passe errada custa quase o mesmo que um pedido completo, e sem palavra-passe o pedido é
imediato. A diferença está na verificação da palavra-passe com BCrypt (`BCryptPasswordEncoder`, no
`SecurityConfig`), que é propositadamente lenta e **corre em todos os pedidos**, porque o HTTP Basic
reenvia as credenciais sempre. Fica, por estimativa (145 ms menos 137 ms), uns **10 ms** para o cálculo
do perfil e a base de dados.

Consequência: com mais utilizadores em simultâneo, o limite é a CPU gasta no BCrypt, e não o perfil.
Alternativas como tokens (JWT) foram rejeitadas neste sprint (ADR-006), por isso fica como observação
para uma medição futura, não como alteração.

## 6. Limitações

- É uma baseline (1 utilizador, 20 pedidos), **não um teste de carga**: não diz como o sistema se
  comporta com muitos utilizadores.
- O primeiro pedido é o mais lento (165 ms): inclui a ligação e o aquecimento da JVM.
- O JMeter, o backend e a base de dados correm na mesma máquina, sem rede real nem HTTPS.
- O dataset é pequeno (23 estudantes, poucos dados por perfil). Com mais notas por estudante, o cálculo
  do perfil pesa mais.
- Só se mediu um endpoint e um utilizador. Os valores mudam de máquina para máquina: para comparar,
  repetir sempre no mesmo ambiente.

## 7. Ficheiros

| Ficheiro | O que é |
|---|---|
| `studymatch-baseline.jmx` | o plano de teste |
| `run-baseline.sh` | corre o plano e gera o relatório |
| `student-ids.csv` | ids dos estudantes demo (gerado pelo script) |
| `results/baseline.jtl` | resultados em bruto, um por pedido |
| `results/statistics.json` | resumo da corrida (a tabela da secção 4) |
| `results/report-baseline.zip` | o dashboard HTML (abrir `index.html` depois de extrair). A pasta extraída não vai para o Git: tem mais de 100 ficheiros de JavaScript e CSS gerados, que fariam falhar a análise do SonarCloud |
