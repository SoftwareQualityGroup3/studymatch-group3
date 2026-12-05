# Melhoria 1 (design e manutenibilidade): refatoração do `GroupOptimizer.applyBestSwap`

Melhoria feita no âmbito da Issue #144 (S3-35). Corrige o problema de código mais relevante apontado pelo SonarQube no backend: um método com complexidade cognitiva 22, quando o limite recomendado é 15.

- **Data:** 5 de dezembro de 2026
- **Código medido:** `main` no commit `6f8d2aa` (antes) e o ramo `feature/144-refatorar-apply-best-swap`, criado a partir desse commit (depois)
- **Âmbito:** só o backend
- **Ferramentas:** SonarQube local (versão 26.11), JUnit, JaCoCo e Postman (Newman), com os comandos do [README](../../README.md) e do [plano de testes](../testing/test-strategy.md)

## Resumo para a demonstração

| | |
| --- | --- |
| **Before** | `applyBestSwap` tem mais de 40 linhas, quatro ciclos aninhados e cinco variáveis para guardar a melhor troca. Complexidade cognitiva 22. |
| **Problem** | O SonarQube aponta-o como o método mais complexo do projeto (22 em 15). Procurar a troca e aplicá-la estão misturados, o que torna o método difícil de ler e de alterar. |
| **Improvement** | A procura passou para métodos pequenos com um só motivo para mudar, e as cinco variáveis passaram a um `record Swap`. O comportamento é o mesmo. |
| **After** | O método mais complexo do `GroupOptimizer` passou de 22 para 9. O SonarQube deixou de apontar o ficheiro (issues de manutenibilidade 3 para 2). Os 910 testes e os 83 pedidos do Postman passam como antes. |

## 1. Como foi escolhido o alvo

O perfil `Sonar way core`, que o SonarQube usa por omissão, não tem ativa a regra de complexidade cognitiva. Por isso a primeira análise do backend (SonarQube local, 5 de dezembro) deu 0 issues de manutenibilidade, apesar de haver métodos acima do limite.

Foi criado o perfil local `StudyMatch Java`, uma cópia do `Sonar way core` com **uma única regra a mais**: `Cognitive Complexity of methods should not be too high` (S3776, limite 15). Depois de associar o projeto a este perfil e repetir a análise sobre o mesmo commit, o SonarQube passou a apontar três métodos:

| Método | Ficheiro | Linha | Complexidade cognitiva |
| --- | --- | --- | --- |
| `applyBestSwap` | `GroupOptimizer` | 112 | **22** |
| `helpRelations` | `GroupExplainer` | 64 | 19 |
| `bestHelp` | `GroupEvaluator` | 92 | 16 |

O issue #144 sugeria três candidatos a verificar. Nenhum deles é o mais relevante:

| Candidato | Resultado |
| --- | --- |
| `ProfileCalculator.calculateForCompetency` | O ficheiro tem 18 no total e o método mais pesado, 13, fica abaixo do limite. |
| `ColdStartCalculator` | 6 no total do ficheiro. |
| `GroupMatcher` | Não tem nenhuma issue de complexidade. |

O alvo escolhido foi o `applyBestSwap`, por ser o método mais complexo do projeto, por fazer parte do algoritmo central de matching (otimização por trocas, ADR-005) e por estar coberto pela suite de testes (910 testes a passar antes da alteração). Os outros dois métodos ficam fora desta melhoria (ver secção 6).

> O SonarQube só lista os métodos acima do limite. Os valores por método abaixo de 15 e os dos métodos novos (secção 4) foram calculados com as regras da complexidade cognitiva e conferem com o SonarQube nos totais por ficheiro (`GroupOptimizer`: 35 antes e 30 depois, nos dois casos iguais ao do SonarQube).

## 2. Problema e evidência

**Evidência do SonarQube (antes):**

- Maintainability: 3 issues em aberto, todas de complexidade cognitiva.
- `GroupOptimizer`: complexidade cognitiva 35 no ficheiro, dos quais 22 só no `applyBestSwap`. A issue diz: "Refactor this method to reduce its Cognitive Complexity from 22 to the 15 allowed".
- Cobertura 79,7% e duplicação 0,0%.

![Dashboard antes](improvement-1/antes-dashboard.png)

![Issues antes](improvement-1/antes-issues.png)

![Complexidade cognitiva antes](improvement-1/antes-complexidade.png)

**O problema no código.** O método escolhe, entre todos os pares de estudantes de grupos diferentes, a troca que mais aumenta a pontuação J, e aplica-a:

```java
private boolean applyBestSwap(List<List<MatchingStudent>> groups) {
    double bestGain = MIN_GAIN;
    int bestA = -1;
    int bestB = -1;
    int bestX = -1;
    int bestY = -1;

    for (int a = 0; a < groups.size(); a++) {
        for (int b = a + 1; b < groups.size(); b++) {
            double before = evaluator.evaluate(groups.get(a)).j() + evaluator.evaluate(groups.get(b)).j();

            for (int x = 0; x < groups.get(a).size(); x++) {
                for (int y = 0; y < groups.get(b).size(); y++) {
                    List<MatchingStudent> newA = swapped(groups.get(a), x, groups.get(b).get(y));
                    List<MatchingStudent> newB = swapped(groups.get(b), y, groups.get(a).get(x));

                    if (welcomed(newA) > welcomedLimit || welcomed(newB) > welcomedLimit) {
                        continue;
                    }

                    double gain = evaluator.evaluate(newA).j() + evaluator.evaluate(newB).j() - before;
                    if (gain > bestGain) {
                        bestGain = gain;
                        bestA = a;
                        bestB = b;
                        bestX = x;
                        bestY = y;
                    }
                }
            }
        }
    }

    if (bestA < 0) {
        return false;
    }

    MatchingStudent fromA = groups.get(bestA).get(bestX);
    groups.get(bestA).set(bestX, groups.get(bestB).get(bestY));
    groups.get(bestB).set(bestY, fromA);
    return true;
}
```

Problemas:

- **Aninhamento:** quatro ciclos `for`, com um `if` com `||` e um `continue` dentro do mais interno. Cada nível de aninhamento acrescenta à complexidade cognitiva.
- **Várias responsabilidades:** percorrer pares de grupos, avaliar trocas, aplicar a regra dos estudantes sem evidência (`welcomedLimit`), guardar a melhor troca e aplicá-la.
- **Estado espalhado:** a melhor troca vive em cinco variáveis soltas (`bestGain`, `bestA`, `bestB`, `bestX`, `bestY`), com `-1` a indicar "nenhuma".

## 3. Melhoria (modificação)

O método passou a ser composto por passos pequenos, cada um com um só motivo para mudar. A melhor troca passou a ser um `record` imutável.

```java
/** Aplica a troca que mais aumenta J; devolve false se nenhuma melhorar. */
private boolean applyBestSwap(List<List<MatchingStudent>> groups) {
    Swap best = findBestSwap(groups);
    if (best == null) {
        return false;
    }
    apply(groups, best);
    return true;
}

/** Percorre os pares de grupos por ordem e guarda a melhor troca; null se nenhuma melhorar. */
private Swap findBestSwap(List<List<MatchingStudent>> groups) {
    Swap best = null;
    double bestGain = MIN_GAIN;

    for (int a = 0; a < groups.size(); a++) {
        for (int b = a + 1; b < groups.size(); b++) {
            Swap candidate = bestSwapBetween(groups.get(a), a, groups.get(b), b, bestGain);
            if (candidate != null) {
                best = candidate;
                bestGain = candidate.gain();
            }
        }
    }
    return best;
}

/** Melhor troca entre dois grupos com ganho superior a minGain; null se não houver. */
private Swap bestSwapBetween(List<MatchingStudent> groupA, int a,
                             List<MatchingStudent> groupB, int b,
                             double minGain) { ... }

private boolean exceedsWelcomedLimit(List<MatchingStudent> newA, List<MatchingStudent> newB) { ... }

private static void apply(List<List<MatchingStudent>> groups, Swap swap) { ... }

/** Troca do estudante indexA do grupo groupA com o estudante indexB do grupo groupB. */
private record Swap(int groupA, int indexA, int groupB, int indexB, double gain) {
}
```

(O ficheiro completo está em `backend/src/main/java/pt/studymatch/service/matching/GroupOptimizer.java`.)

| Responsabilidade | Antes | Depois |
| --- | --- | --- |
| Aplicar a melhor troca e dizer se houve | no mesmo método | `applyBestSwap` |
| Percorrer os pares de grupos e guardar a melhor troca | no mesmo método | `findBestSwap` |
| Procurar a melhor troca entre dois grupos | no mesmo método | `bestSwapBetween` |
| Regra dos estudantes sem evidência | condição solta no ciclo | `exceedsWelcomedLimit` |
| Trocar os dois estudantes | no fim do método | `apply` |
| Representar a melhor troca | cinco variáveis e `-1` | `record Swap` |

**O comportamento não muda.** A pesquisa percorre os mesmos pares e os mesmos estudantes pela mesma ordem; os ganhos calculam-se com as mesmas expressões; e a troca só substitui a melhor encontrada quando o ganho é estritamente maior, tal como antes. O desempate (a primeira troca com o ganho máximo) e o determinismo da classe (a mesma entrada dá sempre os mesmos grupos) ficam, por isso, intactos. Não foi preciso alterar nem acrescentar testes.

## 4. Modificação e verificação (antes e depois)

Todos os valores do SonarQube e do JaCoCo vêm de análises completas (`clean verify` mais SonarQube) sobre o mesmo commit base (`6f8d2aa`), antes e depois da alteração.

| Medida | Antes | Depois |
| --- | --- | --- |
| Complexidade cognitiva de `applyBestSwap` (SonarQube) | **22** | 1 |
| Método mais complexo do `GroupOptimizer` | 22 (`applyBestSwap`) | 9 (`bestSwapBetween`) |
| Complexidade cognitiva do ficheiro `GroupOptimizer` (SonarQube) | 35 | 30 |
| Complexidade cognitiva do projeto (SonarQube) | 320 | 315 |
| Issues de manutenibilidade em aberto (SonarQube) | **3** | **2** |
| Rating de manutenibilidade | A | A |
| Issues de segurança (SonarQube) | 3 | 3 (não alteradas, ver secção 6) |
| Cobertura (SonarQube, a partir do JaCoCo) | 79,7% | 79,8% |
| Duplicação | 0,0% | 0,0% |
| Classes analisadas pelo JaCoCo | 132 | 133 (o `record Swap`) |
| Testes JUnit | 910 executados, 0 falhas, 0 erros | 910 executados, 0 falhas, 0 erros |
| Postman (Newman, perfil `demo`) | 83 pedidos, 198 asserções, 0 falhadas (corrida da S3-30, PR #188) | 83 pedidos, 198 asserções, 0 falhadas |

![Dashboard depois](improvement-1/depois-dashboard.png)

![Issues depois](improvement-1/depois-issues.png)

![Complexidade cognitiva depois](improvement-1/depois-complexidade.png)

Leitura dos resultados:

- A issue do `GroupOptimizer` desapareceu da lista. Ficam as duas dos outros ficheiros (`GroupEvaluator` L92 e `GroupExplainer` L64), que não fazem parte desta melhoria.
- O total do projeto desce menos (5 pontos) do que a complexidade do método (13 pontos). Dividir um método em vários não elimina decisões: os ciclos e as condições continuam lá. O que muda é que deixam de estar todos aninhados no mesmo método, que é o que o cálculo da complexidade cognitiva penaliza e o que torna o código difícil de ler.
- A cobertura sobe 0,1 pontos (79,7% para 79,8%); é uma variação pequena, consequência de o código novo ser executado pelos testes existentes, e não um objetivo da melhoria.
- Os testes e o Postman passam como antes, e a coleção Postman cobre os fluxos da API, incluindo a geração de grupos.

## 5. Como repetir a medição

SonarQube local, JaCoCo e JUnit (backend, com as variáveis do `.env` carregadas e `DB_NAME=studymatch_test`; ver o [README](../../README.md) do projeto):

```powershell
cd backend
$env:SONAR_HOST_URL = "http://localhost:9000"
$env:SONAR_TOKEN = Read-Host "Token do SonarQube" -MaskInput
.\mvnw.cmd clean verify org.sonarsource.scanner.maven:sonar-maven-plugin:5.8.0.7211:sonar
```

Para a regra da complexidade cognitiva, o projeto tem de usar um perfil Java com a regra S3776 ativa (aqui, o perfil local `StudyMatch Java`, cópia do `Sonar way core`).

Postman (backend a correr com o perfil `demo`, passo 8 do [README](../../README.md)):

```powershell
npx --yes newman run postman\StudyMatch.postman_collection.json `
  --env-var baseUrl=http://localhost:8080 `
  --env-var saUsername=demo.sa --env-var saPassword=StudyMatchDemo1 `
  --env-var docenteUsername=demo.docente2 --env-var docentePassword=StudyMatchDemo1 `
  --env-var estudanteUsername=demo001 --env-var estudantePassword=StudyMatchDemo1
```

## 6. Limitações e próximos passos

- **Outros dois métodos acima do limite.** `GroupExplainer.helpRelations` (19) e `GroupEvaluator.bestHelp` (16) continuam apontados. `bestHelp` está a 1 ponto do limite; `helpRelations` tem lógica de percorrer relações e de formar texto misturada. São os candidatos naturais para uma próxima refatoração.
- **O perfil `StudyMatch Java` é local.** O SonarCloud das pull requests só analisa o frontend, por isso esta regra não afeta o Quality Gate da equipa. Para a regra passar a valer para todos, teria de ser ativada no perfil do SonarQube usado pela equipa.
- **As 3 issues de segurança do backend não foram tratadas.** Não são falhas: o segredo apontado (`DemoDataLoader`, L267 e L52) é a palavra-passe pública do perfil de demonstração (`StudyMatchDemo1`, documentada no README), e o CSRF desativado (`SecurityConfig`, L58) está justificado no código, porque a API é stateless e usa HTTP Basic sem cookies de sessão. Mantêm o rating de segurança em E, mas são falsos positivos justificados.
- **Complexidade cognitiva não é a única medida de qualidade.** O resultado aqui descrito mostra que o método ficou mais simples de ler e de alterar, não que o algoritmo ficou mais rápido ou mais correto: o desempenho e o resultado são os mesmos.
