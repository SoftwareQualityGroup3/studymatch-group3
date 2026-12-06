# Resumo de qualidade e métrica adicional

Interpretação das métricas da S3-33 (#142), feita no âmbito da Issue #143 (S3-34).

- **Data:** 3 de dezembro de 2026
- **Código medido:** `main` no commit `8c75929` (merge da PR #174), com 240 testes (0 falhas, 0 erros)
- **Âmbito:** só o backend
- **Ferramentas:** JaCoCo e PIT executados de novo nesta data; SonarQube com os valores da [primeira medição](README.md) (1 de dezembro), que não foi repetida
- **Atualização:** os valores deste documento são de 3 de dezembro. A medição final, com o código do Sprint 3 e o SonarQube repetido, está em [`medicao-final.md`](medicao-final.md)

A medição da S3-33 foi feita antes de entrar o código de geração de grupos (PR #172) e o carregador de dados de demonstração (PR #174). Por isso, o JaCoCo e o PIT foram executados de novo, com os mesmos comandos do [README](README.md). Ao PIT foram acrescentadas as opções `-DoutputFormats=CSV,HTML -DtimestampedReports=false`, para obter a lista de mutantes.

O algoritmo de matching final (S3-15, #171) ainda não está na `main`. O código de matching medido é a `SequentialGroupMatcher`, uma implementação **provisória** que divide os estudantes por ordem de id.

## 1. Tabela de métricas

| Métrica | Resultado | S3-33 (1 dez.) | Interpretação |
| --- | --- | --- | --- |
| Line Coverage | 66,8% (1043 de 1561) | 73,6% | Desceu porque entraram 550 linhas novas. Só o `DemoDataLoader` (perfil `demo`, sem testes) tem 115 linhas a 0%; sem ele, a cobertura seria 72,1%. O resto da descida vem de classes sem testes unitários (ver secção 2). |
| Branch Coverage | 60,5% (230 de 380) | 69,9% | Mais baixa do que a de linhas: há código executado pelos testes sem que todos os caminhos de decisão sejam verificados. O caso mais relevante é o `GroupGenerationService` (5 de 12 ramos). |
| Cyclomatic Complexity | 663 (JaCoCo) | 465 (JaCoCo) / 421 (SonarQube) | Cresce com o tamanho do código. Nenhum método passa de 13 (ver secção 3). O JaCoCo mede o bytecode e dá valores mais altos do que o SonarQube. |
| Duplicated Lines | 0,0% (SonarQube, S3-33) | 0,0% | Sem duplicação literal. O SonarCloud também indica 0,0% no código novo da PR #172. Há duplicação de estrutura que a ferramenta não deteta (ver secção 4). |
| Maintainability Issues | 0, rating A (SonarQube, S3-33) | 0 | O SonarCloud indica 0 issues novas na PR #172. A revisão manual encontrou um problema de consistência da API (ver secção 5). |
| Métrica da equipa: pontuação de mutação (PIT, pacote `service`) | 55,5% (177 de 319 mutantes) | 73,7% (140 de 190) | Ver secção 6. A força dos testes (mortos entre os mutantes cobertos) é 89,8% (177 de 197), contra 95,2% na S3-33. |

## 2. Código crítico com cobertura fraca

| Área | Classe | Linhas | Ramos | PIT (mortos / gerados) | Decisão |
| --- | --- | --- | --- | --- | --- |
| Perfil | `ProfileCalculator` | 41/43 | 24/28 | 29/29 | Suficiente |
| Perfil | `ProfileService` | 15/15 | 7/8 | 4/4 | Suficiente |
| Cold start | `ColdStartCalculator` | 16/16 | 13/14 | 21/21 | Suficiente |
| Cold start | `TestScorer` | 19/19 | 4/4 | 6/6 | Suficiente |
| Cold start | `LevelTestService` | 94/133 | 37/62 | 44/66 | **Mais testes** |
| Matching | `GroupGenerationService` | 103/114 | 5/12 | 20/32 | **Mais testes** |
| Matching | `SequentialGroupMatcher` | 25/25 | 10/10 | 17/20 | Não investir: é provisória |

**Perfil:** bem testado. O PIT não deixou sobreviver nenhum mutante. Não são precisos mais testes.

**Cold start:** o cálculo (`ColdStartCalculator` e `TestScorer`) está bem testado, mas o `LevelTestService` não. Sobreviveram 5 mutantes e 17 não têm cobertura. O teste `programmingIsUnavailableAndTheAttemptIsNotUsed` passa pela razão errada: o banco de perguntas de Programação do teste está vazio, e o serviço lança a mesma `TestUnavailableException` mesmo sem a verificação do executor. O teste só verifica o tipo da exceção, por isso não distingue as duas causas. Também não há testes do executor indisponível ao retomar e ao consultar um teste, nem da informação do problema de Programação na resposta. **Decisão:** corrigir esse teste (preparar um banco completo e verificar a mensagem) e acrescentar os restantes na S3-24 (#132).

**Matching e grupos:** o `GroupGenerationService` tem boa cobertura de linhas (90,4%), mas só 5 de 12 ramos. Os mutantes sobreviventes mostram que os testes não verificam:

- as competências cobertas devolvidas em `GET /api/me/groups` (linha 214: a lista pode ficar sempre vazia sem nenhum teste falhar);
- o conteúdo de cada geração no histórico (linha 122) e de cada grupo na consulta de uma geração (linha 191).

**Decisão:** acrescentar estes testes na S3-26 (#134). A `SequentialGroupMatcher` vai ser substituída pela S3-15; quando o algoritmo final entrar, a medição tem de ser repetida. O código de `service.matching` já está incluído no âmbito do PIT.

**Fora destas três áreas**, há classes sem testes unitários:

- `StudentService` (7,7%): é usada em todo o CRUD de estudantes e não tem teste unitário. Os testes Postman (S3-29) cobrem-na ao nível da API, mas o JaCoCo não os conta. **Decisão:** acrescentar um `StudentServiceTest`.
- `GroupingContextService` (11,5%) e `AccessPolicy` (50%): já cobertas pelas issues S3-25 (#133) e S3-27 (#135).
- `DockerCodeRunner` e `CodeHarness` (0%): precisam de Docker e foram testadas manualmente (`docs/security/code-runner.md`); nos testes automáticos é usado o `FakeCodeRunner`. **Decisão:** aceitar.
- `DemoDataLoader` (0%): só corre com o perfil `demo`. **Decisão:** aceitar.

## 3. Complexidade

| Método | Complexidade (JaCoCo) | Ramos cobertos |
| --- | --- | --- |
| `CourseUnit` (construtor) | 13 | 19 de 24 |
| `ProfileCalculator#calculateForCompetency` | 10 | 14 de 18 |
| `AcademicRecord#apply` | 9 | 12 de 16 |
| `LevelTestService#answer` | 8 | 10 de 14 |

O método mais complexo é o **construtor de `CourseUnit`** (13).

**Causa:** o construtor valida todos os dados de entrada. Código e nome obrigatórios (`null` ou vazio), ECTS positivo, mapa de pesos obrigatório e, para cada peso, competência e valor não nulos e dentro de [0, 1]. Cada `||` e cada `if` conta para a complexidade, e o ciclo sobre os pesos soma mais duas condições.

**Decisão: aceitável.** As validações são sequenciais e independentes, sem ramos encadeados, e cada uma lança uma exceção com mensagem própria. Por isso o código é fácil de ler apesar do valor 13. Validar no construtor garante que não existe uma `CourseUnit` inválida. O SonarQube não reportou nenhuma issue de complexidade cognitiva. O único ponto a melhorar é a cobertura: faltam 5 dos 24 ramos.

## 4. Duplicação

O SonarQube não encontrou linhas duplicadas (0,0%). A revisão do código encontrou duas duplicações de estrutura:

| Blocos | Descrição | Decisão |
| --- | --- | --- |
| `QuestionBankLoader` e `ProgrammingBankLoader` | O mesmo padrão: procurar ficheiros JSON, converter `IOException` em `UncheckedIOException` e gravar só os itens que ainda não existem | **Não refatorar.** São cerca de 15 linhas cada, com formatos de ficheiro diferentes. Uma classe base comum acrescentaria acoplamento para pouco ganho. |
| `SequentialGroupMatcher#sizesFor` e o futuro `GroupSizePlanner` (S3-13, #122) | O mesmo cálculo de tamanhos de grupo (4 ou 5) vai existir em dois sítios | **Remover** `sizesFor` quando o `GroupSizePlanner` for integrado na geração (passo 4 da S3-13). |

## 5. Manutenibilidade

**Finding:** o `GlobalExceptionHandler` não trata a `HttpMessageNotReadableException`. Um pedido com JSON malformado responde 400 com o corpo por omissão do Spring Boot (`timestamp`, `status`, `error`, `path`), e não com o formato comum da API (`fieldErrors`). Foi confirmado pelo teste Postman 2.4 (S3-29), que teve de verificar este formato diferente.

**Porque importa:** o contrato de erros da API fica inconsistente. O frontend e quem usa a API têm de tratar dois formatos de erro para o mesmo código 400. Qualquer alteração ao formato comum terá de ser feita em dois sítios. O problema não aparece no SonarQube, porque não é um erro de código, é uma omissão no desenho.

**Decisão:** corrigir.

**Ação:** acrescentar ao `GlobalExceptionHandler` um handler para `HttpMessageNotReadableException`, que devolva 400 com `fieldErrors.general` e uma mensagem sem detalhes internos. Acrescentar um teste no `GlobalExceptionHandlerTest` e atualizar as asserções do teste Postman 2.4. Pode ser feito numa issue própria ou na S3-35 (#144).

## 6. Métrica adicional: pontuação de mutação (PIT)

**Porque é útil:** a cobertura só diz que uma linha foi executada por um teste, não que o teste verificaria um erro nessa linha. O PIT introduz pequenos erros no código (por exemplo, trocar `<` por `<=` ou devolver `null`) e verifica se algum teste falha. Assim mede se os testes **detetam erros**, e não só se passam pelo código.

**Âmbito:** classes e testes de `pt.studymatch.service` (inclui `service.matching`).

| Estado | Mutantes |
| --- | --- |
| Mortos (detetados) | 177 |
| Sem cobertura | 122 |
| Sobreviventes | 20 |
| **Total** | **319** |

**Pontuação:** 55,5% (177 de 319). **Força dos testes:** 89,8% (177 de 197 cobertos).

### Mutantes sem cobertura (122)

A maior parte está em código sem testes unitários. 52 são do código que executa Programação em Docker (`DockerCodeRunner` 34, `CodeHarness` 12, `ExecutionResult` 6), que é testado manualmente. Sem esse código, a pontuação seria 66,3% (177 de 267). Os restantes estão sobretudo no `GroupingContextService` (22), no `LevelTestService` (17), no `StudentService` (11) e no `GroupGenerationService` (9).

### Mutantes sobreviventes (20)

| Classe | Mutantes | O que não é verificado | Relevância |
| --- | --- | --- | --- |
| `LevelTestService` | 5 | Linhas 99 e 254: a verificação do executor pode ser removida ou invertida sem o teste falhar, porque o teste existente também falha por falta de perguntas e só verifica o tipo da exceção. Linhas 93 e 127: não há teste do executor indisponível ao retomar e ao consultar. Linha 245: a informação do problema de Programação na resposta não é verificada. | Alta: regra de negócio do cold start (S3-24) |
| `GroupGenerationService` | 3 | Linhas 122, 191 e 214: o conteúdo do histórico, os grupos de uma geração e as competências cobertas em `GET /api/me/groups` | Alta: dados devolvidos ao docente e ao estudante (S3-26) |
| `SequentialGroupMatcher` | 3 | Linha 58: não há teste com exatamente 4 estudantes (limite). Linha 56: o cálculo do número de grupos. Linha 25: o nome da estratégia. | Baixa: classe provisória |
| `QuestionBankLoader` | 5 | O texto das opções carregado do JSON e a chamada em `run` | Média: um erro de leitura das opções passaria despercebido |
| `ProgrammingBankLoader` | 2 | Não carregar problemas que já existem (linha 60) e a chamada em `run` | Baixa: só afeta o arranque |
| `SelfAssessmentService` | 2 | O valor devolvido ao gravar (linhas 51 e 73) | Baixa: a autoavaliação vai ser substituída (S3-24) |

### Comparação com a S3-33

A pontuação desceu de 73,7% para 55,5%. O código novo trouxe 129 mutantes, e muitos estão em classes sem testes unitários ou com testes que só verificam o código HTTP e não os dados. A força dos testes manteve-se alta (89,8%): quando o código é executado pelos testes, quase todos os erros são detetados. O caso do `LevelTestService` mostra que um teste pode passar sem verificar a regra que pretende testar. **A prioridade é cobrir o código que não tem testes, mais do que reforçar os testes existentes.** As ações estão nas secções 2 e 5.
