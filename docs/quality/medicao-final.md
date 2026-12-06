# Medição final de qualidade

Repetição da [primeira medição](README.md) (S3-33, #142) com o código final do Sprint 3, depois do congelamento de funcionalidades. Usa os mesmos comandos, e complementa o [resumo de qualidade](quality-summary.md) (S3-34, #143), cujos valores são de 3 de dezembro.

- **Data:** 6 de dezembro de 2026
- **Código medido:** `main` no commit `f01f776` (merge da PR #201), com a versão 1.0.0
- **Âmbito:** só o backend. O frontend é analisado pelo SonarCloud em cada Pull Request e tem 300 testes (Vitest).
- **Testes:** 1005 testes (0 falhas, 0 erros, 0 ignorados), com `./mvnw clean verify` e `DB_NAME=studymatch_test`
- **Ferramentas:** JaCoCo 0.8.16, PIT 1.30.0 e SonarQube Community Build 26.11.0 (local), com o perfil de qualidade `StudyMatch Java`
- **Como repetir:** os comandos estão em [Como reproduzir](README.md#como-reproduzir)

## 1. Resultados e comparação

| Métrica | Final (6 dez.) | 3 dez. | S3-33 (1 dez.) |
| --- | --- | --- | --- |
| Testes automatizados | 1005 | 240 | 190 |
| Cobertura de linhas (JaCoCo) | 83,3% (1517 de 1822) | 66,8% (1043 de 1561) | 73,6% (744 de 1011) |
| Cobertura de ramos (JaCoCo) | 80,6% (440 de 546) | 60,5% (230 de 380) | 69,9% (200 de 286) |
| Cobertura combinada (SonarQube) | 82,6% | não repetida | 72,8% |
| Complexidade ciclomática | 807 (JaCoCo) / 723 (SonarQube) | 663 (JaCoCo) | 465 (JaCoCo) / 421 (SonarQube) |
| Complexidade cognitiva (SonarQube) | 315 | não repetida | 145 |
| Linhas duplicadas (SonarQube) | 0,0% | não repetida | 0,0% |
| Issues de manutenibilidade | 2, rating A | não repetida | 0, rating A |
| Issues de fiabilidade | 0, rating A | não repetida | 0, rating A |
| Issues de segurança | 3, rating E | não repetida | 1, rating D |
| Quality gate | Passed | não repetida | Passed |
| Pontuação de mutação (PIT, `service`) | 81,1% (421 de 519 mutantes) | 55,5% (177 de 319) | 73,7% (140 de 190) |
| Força dos testes (PIT) | 92,9% (421 de 453 cobertos) | 89,8% | 95,2% |

As percentagens de linhas e de ramos do JaCoCo são calculadas a partir dos valores do relatório (1822 linhas, das quais 305 não cobertas, e 546 ramos, dos quais 106 não cobertos). O relatório mostra apenas as percentagens das instruções (76%) e dos ramos (80%), truncadas. A cobertura combinada do SonarQube (82,6%) confirma o cálculo: (1517 + 440) / (1822 + 546).

![Relatório do JaCoCo](final-jacoco.png)

## 2. Cobertura

A cobertura de linhas subiu de 73,6% para 83,3%, e a de ramos de 69,9% para 80,6%, apesar de o código ter crescido (de 1011 para 1822 linhas a cobrir). Em relação a 3 de dezembro (66,8% e 60,5%), a subida coincide com a entrada do algoritmo de matching final (`service.matching`, a 99% de instruções), que não existia na `main` nessa data, e com o aumento dos testes de 240 para 1005.

| Pacote (`pt.studymatch`) | Instruções | Ramos |
| --- | --- | --- |
| `service.matching` | 99% | 98% |
| `controller` | 100% | 100% |
| `exception` | 100% | n/a |
| `security` | 94% | 66% |
| `dto` | 93% | 90% |
| `domain` | 87% | 77% |
| `service` | 76% | 73% |
| raiz | 37% | n/a |
| `config` | 18% | 20% |
| `repository` | 0% | n/a |
| **Total** | **76%** | **80%** |

O pacote `config` tem a cobertura mais baixa porque inclui o `DemoDataLoader`, que só corre com o perfil `demo` e que foi aceite sem testes automáticos (ver [resumo de qualidade](quality-summary.md#2-código-crítico-com-cobertura-fraca)). O pacote `repository` só tem interfaces do Spring Data, e o JaCoCo conta nele apenas 1 linha.

O SonarQube mostra, para o código novo desde a versão `0.0.1-SNAPSHOT`, 0 issues novas, 100% de cobertura (28 linhas a cobrir) e 0,0% de duplicação (1,2 mil linhas).

![Resumo do SonarQube e quality gate](final-sonarqube-resumo.png)

## 3. Complexidade e manutenibilidade

A complexidade ciclomática do SonarQube passou de 421 para 723, e a cognitiva de 145 para 315, porque o código mais do que duplicou. Os ficheiros mais complexos são os do matching e o `LevelTestService`:

| Ficheiro | Complexidade ciclomática | Complexidade cognitiva |
| --- | --- | --- |
| `GroupExplainer` | 56 | 51 |
| `LevelTestService` | 51 | 29 |
| `GroupEvaluator` | 39 | 37 |
| `GroupOptimizer` | 39 | 30 |

![Complexidade total](final-sonarqube-complexidade-total.png)

![Complexidade por ficheiro](final-sonarqube-complexidade-ficheiros.png)

O SonarQube regista **2 issues de manutenibilidade**, ambas de complexidade cognitiva acima do limite de 15, com 15 minutos de esforço estimado no total:

| Ficheiro | Linha | Complexidade cognitiva | Limite |
| --- | --- | --- | --- |
| `GroupEvaluator` | 92 | 16 | 15 |
| `GroupExplainer` | 64 | 19 | 15 |

São os outros dois métodos que a [Melhoria 1](improvement-1.md) deixou fora do âmbito. O `GroupOptimizer.applyBestSwap`, que tinha complexidade cognitiva 22, deixou de ser assinalado. **Decisão:** não refatorar nesta versão. Os excessos são pequenos (1 e 4 pontos), os métodos têm testes, e uma alteração ao algoritmo de matching depois do congelamento de funcionalidades arriscaria o comportamento da demonstração. Ficam registados para uma versão seguinte.

![Issues de manutenibilidade](final-sonarqube-manutenibilidade.png)

## 4. Segurança

O SonarQube regista **3 issues de segurança** e o rating de segurança é E (era D com 1 issue). Nenhuma foi corrigida.

| Issue | Ficheiro e linha | Gravidade | Análise |
| --- | --- | --- | --- |
| Revogar e mudar esta palavra-passe, porque está comprometida | `DemoDataLoader`, linha 267 | Blocker | Falso positivo. É a constante `DEMO_PASSWORD` (linha 52) a ser codificada com BCrypt. É a palavra-passe pública das contas de demonstração, documentada no README, e a classe só corre com o perfil `demo` (`@Profile("demo")`). |
| `PASSWORD` detetado numa expressão, rever uma possível palavra-passe fixa | `DemoDataLoader`, linha 52 | Medium | Falso positivo, pela mesma razão. |
| Confirmar que desativar a proteção CSRF do Spring Security é seguro | `SecurityConfig`, linha 58 | High | Já existia na primeira medição. Está justificado no [ADR-006](../decisions/ADR-006-papeis.md): a API é *stateless*, sem sessões nem cookies de autenticação, e cada pedido leva o header `Authorization`. A ressalva sobre a autenticação Basic está em [README.md](README.md#issue-de-segurança-em-aberto). |

As duas issues do `DemoDataLoader` são novas desde a primeira medição, porque o carregador de dados de demonstração entrou depois (PR #174). Não se marcaram como falsos positivos no SonarQube, para que o rating mostre o estado real da análise. As credenciais da base de dados (`DB_USER` e `DB_PASSWORD`) e a palavra-passe do utilizador inicial são lidas de variáveis de ambiente, e o `.env` não é versionado.

![Issues de segurança](final-sonarqube-seguranca.png)

## 5. Mutação (PIT)

O âmbito é o mesmo (`pt.studymatch.service.*`, que inclui `service.matching`), mas agora tem **519 mutantes**, contra 319 em 3 de dezembro, porque o matching final entrou na `main`.

| Estado | Mutantes |
| --- | --- |
| Mortos (detetados) | 421 |
| Sobreviventes | 32 |
| Sem cobertura | 66 |
| **Total** | **519** |

**Pontuação:** 81,1% (421 de 519), contra 55,5% em 3 de dezembro e 73,7% na S3-33. **Força dos testes:** 92,9% (421 de 453 cobertos). A cobertura de linhas das classes mutadas é 86,5% (867 de 1002).

A subida vem dos testes novos do matching e das classes que antes não tinham testes. Os sobreviventes passaram de 20 para 32 (mais mutantes cobertos, e por isso mais para sobreviver) e os mutantes sem cobertura desceram de 122 para 66. Por tipo de mutação, os piores resultados são a remoção de chamadas a métodos `void` (59%, 19 de 32) e os retornos booleanos `false` (67%, 8 de 12), e os melhores são as operações matemáticas (93%) e a negação de condições (87%).

Os números são os do resultado do PIT na consola (1591 testes executados, 8 minutos e 19 segundos). O relatório HTML foi apagado pelo `clean verify` seguinte, por isso não há captura nova. A [captura do PIT](pit.png) da primeira medição mantém-se.

## 6. Resumo

- A cobertura e a pontuação de mutação subiram de forma clara, e o quality gate passou.
- A duplicação continua a 0,0% e não há issues de fiabilidade.
- O rating de segurança é E por causa de 3 issues que analisámos e que não são vulnerabilidades: duas são a palavra-passe pública do perfil de demonstração, e a terceira é o CSRF desativado, justificado no ADR-006.
- Ficam 2 issues de manutenibilidade (complexidade cognitiva de 16 e 19, com limite 15), por tratar.
- Limitações: só o backend foi medido aqui, a medição é de um único computador, e o PIT mede apenas o pacote `service`.
