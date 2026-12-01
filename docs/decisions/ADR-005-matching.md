# ADR-005: Matching “Troca Justa e Resiliência”

## Estado

Proposto

## Contexto

Um grupo adequado não é apenas um grupo com bons níveis. Deve reunir três condições:

- **ajuda mútua:** cada membro tem algo para ensinar e algo para aprender;
- **resiliência:** o grupo não depende de uma só pessoa em cada competência;
- **tratamento justo da falta de informação:** um estudante sem evidência não é tratado como um estudante com nível zero.

O perfil (ADR-004) fornece, por competência, um nível `L` (0 a 20, ou `null`) e uma confiança `T = E/(E+2)`. A confiança é necessária porque um nível apoiado numa única evidência é menos fiável do que um apoiado em várias, o que é frequente no *cold start*.

Esta decisão fixa as características, as fórmulas e os pesos antes da implementação. O algoritmo que procura a distribuição dos estudantes não faz parte deste ADR.

## Decisão

São usadas três características: o nível `L` por competência, a confiança `T` por competência e a geração anterior do mesmo contexto.

Cada grupo é avaliado por:

```text
J = 0,50 × Troca + 0,30 × Resiliência + 0,20 × Equilíbrio − 0,20 × Repetição
```

Os estudantes sem nenhuma evidência são distribuídos pelos grupos, com um máximo de `⌈k/g⌉` por grupo (`k` estudantes sem evidência, `g` grupos). É uma restrição obrigatória e não um termo de `J`.

As definições exatas, as constantes e um exemplo calculado à mão estão em [`../matching-strategy.md`](../matching-strategy.md).

## Consequências

### Positivas

- A qualidade de um grupo é calculável, testável e explicável termo a termo.
- A confiança reduz o peso de níveis apoiados em pouca evidência.
- Quem só ensina ou só aprende não conta para a Troca, o que favorece trocas nos dois sentidos.
- A geração anterior é penalizada, o que incentiva novos colegas.

### Negativas e limitações

- Os limiares e os pesos são escolhas da equipa e não foram validados com dados reais.
- Com uma só evidência, `T ≈ 0,33`, abaixo do limiar de 0,4: um estudante apenas com o teste nunca conta como membro forte na Resiliência.
- A Troca é limitada por `T`, que é sempre inferior a 1, por isso o score 100 não é atingível na prática.
- As quatro competências têm o mesmo peso, mesmo quando o contexto está associado a uma unidade curricular.
- Uma competência sem dados em todo o contexto baixa a Resiliência de todos os grupos.
- Só é considerada a geração imediatamente anterior.
- O caso de uso do contexto de agrupamento prevê um tamanho alvo definido pelo docente; no Sprint 3 os grupos têm 4 ou 5 estudantes.
- Não são consideradas preferências, horários nem relações entre estudantes.

## Alternativas consideradas

### Apenas *snake draft*

Ordenar por nível e distribuir em ziguezague equilibra médias de forma simples, mas não mede ajuda mútua, resiliência por competência nem repetição de colegas.

### Distribuição aleatória

É simples e não favorece ninguém por construção, mas não garante nenhuma das condições acima nem permite explicar porque um grupo foi formado.

### Apenas cobertura de competências

Garante um membro forte em cada competência, mas não mede se há ajuda nos dois sentidos, não distingue um de vários membros fortes e ignora a repetição.
