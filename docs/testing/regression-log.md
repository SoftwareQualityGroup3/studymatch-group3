# Registo de regressão e de alterações aos testes (S3-28)

Este registo mostra que os testes dos sprints anteriores continuam a existir e a passar, e justifica cada teste que foi
alterado ou substituído no Sprint 3. A análise foi feita a 5 de dezembro de 2026.

## Como foi feito

- **Ponto de partida:** a `main` no fim do Sprint 2, no commit `6619c05` (merge da PR #109, 19 de outubro de 2026).
- **Ponto de chegada:** a `main` de hoje (commit `6f8d2aa`) e as duas PRs de frontend ainda por fundir: a PR #168 (login e vistas por papel, issue #120) e a PR #189 (ecrã dos testes de nível, issue #113).
- **Método:** compararam-se os **nomes** de todos os métodos de teste (backend) e de todos os `it(...)` (frontend) nos dois pontos. Um teste que está no ponto de partida e já não está no de chegada aparece na secção "Testes removidos ou substituídos".

## Resumo

| | Fim do Sprint 2 | Hoje |
|---|---|---|
| Testes do backend (métodos) | 109 | 368 na `main` |
| Testes do frontend (`it`) | 67 | 132 com a PR #168; 208 com a PR #189 |
| Ficheiros de teste apagados no backend | | 0 |
| Testes do backend removidos ou substituídos | | 12 (todos por mudança de requisito, ver abaixo) |
| Testes do frontend removidos ou substituídos | | 0 com a PR #168; 9 com a PR #189 (autoavaliação e perfil) |
| Testes desativados (`@Disabled`, `it.skip`, `describe.skip`, `it.todo`, `@Ignore`) | | 0 |

O backend corre 910 execuções de teste (os testes parametrizados contam uma vez por caso), todas a passar (`mvnw clean verify`, 5 de dezembro de 2026). O frontend tem 208 testes a passar com a PR #189 (`npm test`).

## Requisitos que mudaram

| Requisito | O que mudou | Issues |
|---|---|---|
| R1. Autoavaliação de 1 a 5 passou a testes de nível | O perfil deixou de usar a autoavaliação e passou a combinar notas e teste (0,7 / 0,3), com confiança (ADR-004). O ecrã de autoavaliação saiu do frontend. | #111, #112, #113 |
| R2. Autenticação e autorização no backend | Os controllers passaram a exigir login, papéis e propriedade dos dados (ADR-006). | #118, #119 |
| R3. Login e vistas por papel no frontend | As rotas e os ecrãs passaram a depender da sessão. | #120 |
| R4. Reforço dos testes existentes | Mais casos nos testes do Sprint 2, sem retirar nenhum. | #130, #131 |

## Testes removidos ou substituídos

### Backend (todos por R1)

Em `ColdStartCalculatorTest` e `ProfileCalculatorColdStartTest`, a regra do cálculo mudou de "notas + autoavaliação" para "notas + teste de nível". Os testes antigos verificavam uma regra que já não existe, por isso foram reescritos e não adaptados um a um. Entraram em vigor na issue #112 (S3-03).

Os testes foram reescritos em bloco, por isso a tabela agrupa-os por ficheiro e não os liga um a um.

| Ficheiro | Testes removidos | Testes novos |
|---|---|---|
| `ColdStartCalculatorTest` (8 removidos) | `convertsSelfAssessmentToProfileScale`, `usesOnlySelfAssessmentWhenThereIsNoAcademicEvidence`, `usesOnlyAcademicScoreWhenThereIsNoSelfAssessment`, `combinesAcademicScoreAndSelfAssessment`, `returnsNullWhenThereIsNoAcademicEvidenceAndNoSelfAssessment`, `selfAssessmentInfluenceDecreasesWithMoreEvidence`, `rejectsInvalidSelfAssessment`, `rejectsNegativeEvidenceCount` | 8 novos: `usesOnlyTheGradesWhenThereIsNoTest`, `usesOnlyTheTestWhenThereAreNoGrades`, `mixesGradesAndTestWithSeventyThirtyWeights`, `returnsNullWhenThereIsNoEvidenceAtAll`, `aTestScoreOfZeroStillCounts`, `rejectsScoresOutOfRange`, `confidenceGrowsWithTheNumberOfEvidences`, `rejectsNegativeEvidenceForConfidence` |
| `ProfileCalculatorColdStartTest` (4 removidos) | `usesSelfAssessmentWhenThereIsNoAcademicEvidence`, `mixesAcademicScoreAndSelfAssessmentWithOneEvidence`, `selfAssessmentHasLessInfluenceWithThreeEvidences`, `keepsAcademicBehaviourWithoutSelfAssessment` | 6 novos: `usesTheTestWhenThereAreNoGrades`, `mixesGradesAndTest`, `moreGradesRaiseTheConfidenceButNotTheWeights`, `usesOnlyTheGradesWhenThereIsNoTest`, `withoutEvidenceNothingIsInvented`, `aTestOnlyAffectsItsOwnCompetency` |

Os testes da autoavaliação em si (`SelfAssessmentControllerTest`, `SelfAssessmentServiceTest`, `SelfAssessmentTest`) mantêm-se, porque o endpoint do backend ainda existe (marcado como `@Deprecated`, issue #111).

### Frontend (R1, com a PR #189)

| Ficheiro | Teste | Alteração | Motivo |
|---|---|---|---|
| `SelfAssessmentSection.test.jsx` | 7 testes (seletor de 1 a 5, enviar notas, enviar só as escolhidas, só guardar com uma escolha, erro ao guardar, avisar o perfil, não avisar se falhar) | Apagado, com o componente `SelfAssessmentSection` | R1: a autoavaliação saiu do ecrã do estudante |
| `StudentDetailPage.test.jsx` | `mostra a secção de autoavaliação do estudante` | Substituído por 2 testes: o próprio estudante vê os testes de nível e já não vê a autoavaliação; os outros perfis não os veem | R1 |
| `ProfileSection.test.jsx` | `mostra por competência a pontuação, as evidências e a origem` | Renomeado para `...a pontuação, a origem, a confiança e as evidências`; a tabela passou a ter as colunas Competência, Pontuação, Origem, Confiança e Evidências | R1: origem Notas, Teste ou Notas e teste, e confiança por competência |
| `ProfileSection.test.jsx` | `mostra "Sem dados"...` e `mostra o 0 quando...` | Mantêm o nome; as colunas esperadas mudaram | R1 |

As funções `saveSelfAssessment` em `api/students.js` e os seus testes em `api/students.test.js` mantêm-se, porque o endpoint ainda existe.

## Testes alterados sem perder casos

### Backend

| Ficheiro | Alteração | Motivo |
|---|---|---|
| `AcademicRecordControllerTest`, `CourseUnitControllerTest`, `HealthControllerTest`, `SelfAssessmentControllerTest` | `@Import(SecurityConfig.class)` e `@MockitoBean AppUserRepository` | R2 (issue #118): os controllers passaram a exigir autenticação |
| `AcademicRecordControllerTest`, `SelfAssessmentControllerTest` | Testes ajustados à autorização por papel e por propriedade (inclui `linkAnaToStudentOne`) | R2 (issue #119) |
| `AcademicRecordControllerTest` | +2 testes (JSON malformado; lista vazia) | R4 (issue #131) |
| `CourseUnitControllerTest`, `CourseUnitServiceTest` | +1 teste cada (lista vazia; unidade curricular sem competências) | R4 (issue #131) |
| `AcademicRecordTest`, `CourseUnitTest` | +1 teste cada (arredondamento da nota; espaços no código e no nome) | R4 (issue #131) |
| `AcademicRecordServiceTest` | Passa a verificar os dados gravados com `ArgumentCaptor`; mesmo número de testes | R4 (issue #131) |
| `ProfileCalculatorTest` | +1 teste (o resultado não depende da ordem das notas) | R4 (issue #130) |

### Frontend

| Ficheiro | Alteração | Motivo |
|---|---|---|
| `App.test.jsx`, `StudentDetailPage.test.jsx`, `StudentListPage.test.jsx` | Cada teste começa com uma sessão de Serviços Académicos | R3 (PR #168): as rotas passaram a ser protegidas; nenhum teste foi retirado |
| `AcademicHistorySection.test.jsx` | +1 teste (erro de validação na nota) | R4 (issue #131) |

## Como repetir esta verificação

Testes desativados (resultado esperado: nenhuma linha):

```bash
grep -rnE "@Disabled|@Ignore|it\.skip|describe\.skip|test\.skip|it\.todo|xit\(" backend/src frontend/src
```

Testes apagados desde o fim do Sprint 2 (ficheiros de teste com estado `D`; resultado esperado no backend: nenhuma linha):

```bash
git diff --name-status 6619c05 HEAD -- backend/src/test | grep "^D"
```

Suites completas:

```bash
cd backend && ./mvnw clean verify
cd frontend && npm test
```

## A atualizar quando as PRs #168 e #189 forem fundidas

Quando as duas PRs forem fundidas, confirmar que a `main` tem 208 testes no frontend e 0 `@Disabled`, e apagar este aviso.
