# Estratégia de matching

Definições usadas pela decisão [ADR-005](decisions/ADR-005-matching.md).

## 1. Dados de entrada

- `L(i,c)`: nível do estudante `i` na competência `c`, de 0 a 20, ou `null`.
- `T(i,c) = E/(E+2)`: confiança; `E` é o número de evidências (ADR-004).
- Geração anterior: os grupos da geração imediatamente anterior do mesmo contexto, se existir.

As competências são as quatro do ADR-004. `null` nunca é convertido em zero. Os cálculos não têm arredondamentos intermédios.

## 2. Troca

O estudante `i` pode ajudar `j` na competência `c` quando ambos têm nível e:

```text
2 ≤ L(i,c) − L(j,c) ≤ 8
```

Cada relação de ajuda vale `min(T(i,c), T(j,c))`. Para cada membro:

- `ensina(i)`: maior valor das relações em que `i` ajuda um colega do grupo (0 se não houver);
- `aprende(i)`: maior valor das relações em que um colega do grupo ajuda `i` (0 se não houver);
- `Troca(i) = min(ensina(i), aprende(i))`.

Quem só ensina ou só aprende tem `Troca(i) = 0`.

A **Troca do grupo** é a média de `Troca(i)` dos membros com pelo menos um nível. Os membros sem nenhuma evidência não entram na média. Se nenhum membro tiver evidência, vale 0.

## 3. Resiliência

Um membro é **forte** em `c` quando `L(i,c) ≥ 12` e `T(i,c) ≥ 0,4`.

| Membros fortes em `c` | Valor |
|---|---|
| 2 ou mais | 1 |
| 1 | 0,5 |
| 0 | 0 |

A **Resiliência do grupo** é a média dos valores das quatro competências.

## 4. Acolhimento

Um estudante sem evidência tem `L = null` nas quatro competências. Com `k` estudantes nesta situação e `g` grupos, nenhum grupo pode ter mais de `⌈k/g⌉`.

## 5. Equilíbrio

O nível médio de um estudante é a média dos seus níveis não nulos. `M` é a média desses valores para todos os estudantes elegíveis com evidência, e `M_g` a mesma média para os membros do grupo.

```text
Equilíbrio = max(0, 1 − |M_g − M| / 8)
```

Se o grupo não tiver nenhum membro com evidência, vale 0.

## 6. Repetição

```text
Repetição = pares do grupo que estiveram juntos na geração anterior / total de pares do grupo
```

Sem geração anterior, vale 0.

## 7. Avaliação

```text
J = 0,50 × Troca + 0,30 × Resiliência + 0,20 × Equilíbrio − 0,20 × Repetição
score do grupo = 100 × max(0, J), arredondado ao inteiro (0,5 para cima)
```

O `J` de uma distribuição é a média simples dos `J` dos seus grupos.

## 8. Constantes

| Constante | Valor | Justificação |
|---|---|---|
| Diferença mínima de ajuda | 2 | Diferenças menores são pouco significativas numa escala de 0 a 20 |
| Diferença máxima de ajuda | 8 | Uma distância maior dificulta a ajuda entre colegas |
| Nível de membro forte | 12 | Fica acima da fronteira de aprovação (10), com margem |
| Confiança de membro forte | 0,4 | Exige pelo menos duas evidências |
| Fortes para resiliência plena | 2 | A competência não depende de uma só pessoa |
| Escala do Equilíbrio | 8 | Mesma ordem de grandeza da diferença máxima de ajuda |
| Peso da Troca | 0,50 | Objetivo principal |
| Peso da Resiliência | 0,30 | Segunda prioridade |
| Peso do Equilíbrio | 0,20 | Critério complementar |
| Penalização da Repetição | 0,20 | Incentiva a mudança sem se sobrepor à ajuda mútua |

## 9. Exemplo calculado à mão

Oito estudantes, dois grupos de quatro. Cada célula indica `L (E)`. Engenharia de Software é `null` para todos.

| Estudante | Programação | Matemática | Bases de Dados | Nível médio |
|---|---|---|---|---|
| Ana | 16 (2) | 8 (2) | 14 (2) | 38/3 |
| Bruno | 10 (2) | 15 (2) | 12 (2) | 37/3 |
| Carla | 18 (1) | 12 (2) | 6 (2) | 12 |
| Diogo | 15 (6) | 7 (2) | 13 (2) | 35/3 |
| Eva | 9 (2) | 16 (6) | 5 (2) | 10 |
| Filipe | 7 (2) | 13 (2) | 15 (2) | 35/3 |
| Gil | null | null | null | — |
| Helena | null | null | null | — |

Confiança: `E = 1` → 1/3; `E = 2` → 0,5; `E = 6` → 0,75.

`M = (38/3 + 37/3 + 12 + 35/3 + 10 + 35/3) / 6 = 211/18 ≈ 11,722`.

`k = 2` e `g = 2`, por isso cada grupo tem no máximo um estudante sem evidência.

**Geração anterior:** {Ana, Diogo, Eva, Gil} e {Bruno, Carla, Filipe, Helena}.

### Distribuição A

Grupos {Ana, Bruno, Carla, Gil} e {Diogo, Eva, Filipe, Helena}.

| Termo | Grupo A1 | Grupo A2 |
|---|---|---|
| `Troca(i)` | Ana 0,5; Bruno 0,5; Carla 0,5 | Diogo 0,5; Eva 0,5; Filipe 0,5 |
| Troca | 0,5 | 0,5 |
| Fortes em Prog. / Mat. / BD / ES | 1 / 2 / 2 / 0 | 1 / 2 / 2 / 0 |
| Resiliência | (0,5 + 1 + 1 + 0) / 4 = 0,625 | 0,625 |
| `M_g` | 37/3 | 100/9 |
| Equilíbrio | 133/144 | 133/144 |
| Pares repetidos | Ana–Gil, Bruno–Carla: 2/6 | Diogo–Eva, Filipe–Helena: 2/6 |
| `J` | 5/9 ≈ 0,5556 | 5/9 ≈ 0,5556 |
| Score | **56** | **56** |

`J` da distribuição A: **5/9 ≈ 0,5556**.

### Distribuição B (repete a geração anterior)

| Termo | {Ana, Diogo, Eva, Gil} | {Bruno, Carla, Filipe, Helena} |
|---|---|---|
| `Troca(i)` | Ana 0,5; Diogo 0; Eva 0,5 | Bruno 0,5; Carla 1/3; Filipe 0,5 |
| Troca | 1/3 | 4/9 |
| Fortes em Prog. / Mat. / BD / ES | 2 / 1 / 2 / 0 | 0 / 3 / 2 / 0 |
| Resiliência | 0,625 | 0,5 |
| `M_g` | 103/9 | 12 |
| Equilíbrio | 139/144 | 139/144 |
| Repetição | 6/6 = 1 | 6/6 = 1 |
| `J` | 25/72 ≈ 0,3472 | 263/720 ≈ 0,3653 |
| Score | **35** | **37** |

`J` da distribuição B: **57/160 ≈ 0,3563**. A distribuição A é preferível.

### Casos que o exemplo demonstra

- **Só ensina:** em B, Diogo ajuda Eva em Programação (15 − 9 = 6), mas ninguém o pode ajudar, por isso `Troca = 0`.
- **Fora da zona:** diferença 1 (Ana e Diogo em Programação) e diferença 9 (Eva e Diogo em Matemática) não contam.
- **Fronteira incluída:** diferença 8 (Eva e Ana em Matemática, em B) conta.
- **Peso da confiança:** em B, Carla só ensina Programação, com `T = 1/3`.
- **Forte sem fiabilidade:** Carla tem 18 em Programação, mas `T < 0,4`, por isso não conta como forte.
- **Sem evidência:** Gil e Helena ficam em grupos diferentes e não são tratados como zero.

## 10. Tamanhos dos grupos

Os grupos têm 4 ou 5 estudantes. A classe `GroupSizePlanner` transforma o número de estudantes `n` nos tamanhos dos grupos.

**Regra.** Com `g` grupos, é preciso `4g ≤ n ≤ 5g`. Usa-se o menor `g` possível:

```text
g = ceil(n / 5)
possível se e só se 4g ≤ n
```

Se algum número de grupos `g'` serve, este `g` também serve, porque `g ≤ g'` e portanto `4g ≤ 4g' ≤ n`. Os tamanhos são `n div g`, e os primeiros `n mod g` grupos têm mais um estudante. Assim os tamanhos diferem no máximo 1.

| n | g | Tamanhos |
|---|---|---|
| 8 | 2 | 4, 4 |
| 13 | 3 | 5, 4, 4 |
| 20 | 4 | 5, 5, 5, 5 |
| 23 | 5 | 5, 5, 5, 4, 4 |

**Casos impossíveis.** Para `n` = 0, 1, 2, 3, 6, 7 e 11 não existe `g` com `4g ≤ n ≤ 5g`. A geração termina com `InvalidGroupConfigurationException`, que a API devolve como 422. Todos os outros valores de `n` são possíveis.
