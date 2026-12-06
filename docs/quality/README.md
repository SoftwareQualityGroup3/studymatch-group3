# Métricas de qualidade — primeira medição

Primeira medição do backend, feita no âmbito da Issue #142 (S3-33). Foi repetida depois do congelamento de funcionalidades, com os mesmos comandos: ver a [medição final](medicao-final.md) (6 de dezembro de 2026).

- **Data:** 1 de dezembro de 2026
- **Código medido:** `main` no commit `4133b7f` (merge da PR #162), apenas com a configuração das ferramentas adicionada
- **Âmbito:** só o backend

## Versões usadas

| Ferramenta | Versão |
| --- | --- |
| Java (Eclipse Temurin) | 21.0.13 |
| Maven | 3.9.16 |
| MySQL | 8.4.11 |
| JaCoCo | 0.8.16 |
| PIT / pitest-junit5-plugin | 1.30.0 / 1.2.3 |
| SonarScanner para Maven | 5.8.0.7211 |
| SonarQube Community Build (local) | 26.11.0.134175 |

## Resultados

| Métrica | Valor | Ferramenta |
| --- | --- | --- |
| Testes automatizados | 190 (0 falhas, 0 erros, 0 ignorados) | Maven Surefire |
| Cobertura de linhas | 73,6% (744 de 1011) | JaCoCo |
| Cobertura de ramos | 69,9% (200 de 286) | JaCoCo |
| Cobertura combinada (linhas e condições) | 72,8% | SonarQube |
| Complexidade ciclomática | 421 | SonarQube |
| Complexidade cognitiva | 145 | SonarQube |
| Linhas duplicadas | 0,0% | SonarQube |
| Issues de manutenibilidade | 0 (rating A) | SonarQube |
| Issues de fiabilidade | 0 (rating A) | SonarQube |
| Issues de segurança | 1 (rating D) | SonarQube |
| Linhas de código | 3,1 mil | SonarQube |
| Pontuação de mutação (`service`) | 73,7% (140 de 190 mutantes) | PIT |
| Força dos testes (`service`) | 95,2% (140 de 147 mutantes cobertos) | PIT |

Quality gate do SonarQube: **Passed**.

### Cobertura por pacote (JaCoCo)

A coluna das instruções e a dos ramos mostram os valores tal como aparecem no relatório.

| Pacote (`pt.studymatch`) | Instruções | Ramos |
| --- | --- | --- |
| `service` | 75% | 74% |
| `domain` | 77% | 66% |
| `dto` | 68% | 70% |
| `controller` | 61% | 33% |
| `security` | 43% | 50% |
| `config` | 86% | 83% |
| `exception` | 68% | n/a |
| raiz | 37% | n/a |
| `repository` | 0% | n/a |
| **Total** | **73%** | **69%** |

O relatório do JaCoCo mostra 69% nos ramos porque trunca o valor; 200 de 286 corresponde a 69,9%.

## Como interpretar

- **Mutação:** o PIT introduz pequenas alterações no código e verifica se algum teste falha. Dos 190 mutantes, 140 foram detetados, 7 sobreviveram e 43 estão em código que os testes executados pelo PIT não cobrem. A diferença entre a pontuação (73,7%) e a força dos testes (95,2%) mostra que a maior margem de melhoria está na cobertura.
- **Âmbito do PIT:** apenas classes e testes de `pt.studymatch.service`, que inclui os serviços e o cálculo de perfil. Testes de outros pacotes não contam para este resultado. Ainda não existe código de `matching`; quando existir fora deste pacote, tem de ser acrescentado a `targetClasses` e `targetTests`.
- **Valores diferentes entre ferramentas:** o JaCoCo analisa o bytecode e o SonarQube o código-fonte, por isso a complexidade ciclomática difere (465 no JaCoCo, 421 no SonarQube). A cobertura de 72,8% do SonarQube combina linhas e condições: (744 + 200) / (1011 + 286). A cobertura de linhas indicada pelo PIT (70,5%) só considera os testes de `service`.
- **Quality gate:** o quality gate por omissão avalia sobretudo código novo. O resultado *Passed* nesta primeira análise não é uma avaliação do código já existente.
- **Aviso na análise:** o SonarQube assinalou falta de informação de *blame* para o `pom.xml`, que tinha alterações ainda sem commit.

## Issue de segurança em aberto

`config/SecurityConfig.java`, linha 57, severidade *High*: *Make sure disabling Spring Security's CSRF protection is safe here.*

A decisão está justificada no [ADR-006](../decisions/ADR-006-papeis.md): a API é *stateless*, sem sessões nem cookies de autenticação, e cada pedido leva o header `Authorization`.

Há uma ressalva a rever pela equipa. A [documentação do Spring Security (versão 5.0)](https://docs.spring.io/spring-security/site/docs/5.0.x/reference/html/csrf.html) indica que a autenticação Basic também pode ser vulnerável a CSRF, porque um browser que tenha guardado as credenciais volta a enviá-las automaticamente. No código atual, a resposta 401 é construída pelo `GlobalExceptionHandler` sem o header `WWW-Authenticate`, que é o que leva o browser a pedir e guardar credenciais. Este comportamento foi verificado apenas por leitura do código, não foi testado.

A issue não foi corrigida nem marcada como aceite nesta tarefa.

## Como reproduzir

Pré-requisitos: JDK 21, MySQL 8.4 local com a base de dados `studymatch_test` e as variáveis de ambiente da base de dados definidas (ver [como executar](../readme-como-executar.md)), com `DB_NAME=studymatch_test`.

Os comandos são executados em `backend/`. Em Windows, usar `.\mvnw.cmd` em vez de `./mvnw`.

### JaCoCo

```bash
./mvnw clean verify
```

Relatório: `target/site/jacoco/index.html`.

### PIT

```bash
./mvnw test-compile org.pitest:pitest-maven:mutationCoverage
```

Relatório: `target/pit-reports/index.html`.

### SonarQube

Preparação (uma vez):

1. Descarregar o SonarQube Community Build em ZIP e extrair para um caminho curto (ex.: `C:\sonarqube`). O servidor precisa de Java 21 ou 25.
2. Arrancar o servidor (em Windows, `bin\windows-x86-64\StartSonar.bat`).
3. Abrir <http://localhost:9000>, entrar com a conta inicial e alterar a password.
4. Criar um projeto local com a chave `studymatch-backend`.
5. Gerar um token em *My Account → Security*.

O token é passado **apenas por variável de ambiente** e nunca é guardado no repositório.

PowerShell 7:

```powershell
$env:SONAR_HOST_URL = "http://localhost:9000"
$env:SONAR_TOKEN = Read-Host "Token do SonarQube" -MaskInput
.\mvnw.cmd clean verify org.sonarsource.scanner.maven:sonar-maven-plugin:5.8.0.7211:sonar
```

Bash:

```bash
export SONAR_HOST_URL="http://localhost:9000"
read -rs -p "Token do SonarQube: " SONAR_TOKEN && export SONAR_TOKEN
./mvnw clean verify org.sonarsource.scanner.maven:sonar-maven-plugin:5.8.0.7211:sonar
```

O caminho do relatório XML do JaCoCo já está configurado no `pom.xml`.

## Evidências

### SonarQube

![Resumo e quality gate](sonarqube-resumo.png)

![Cobertura e duplicações](sonarqube-cobertura-duplicacoes.png)

![Complexidade](sonarqube-complexidade.png)

![Issue de segurança](sonarqube-seguranca.png)

### JaCoCo

![Relatório do JaCoCo](jacoco.png)

### PIT

![Relatório do PIT](pit.png)
