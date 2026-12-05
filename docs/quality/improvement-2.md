# Melhoria 2 — Correção orientada pelos resultados de performance (S3-36 / #145)

## 1. Problema identificado

Ao calcular o perfil de um aluno (`GET /api/students/{id}/profile`), o
`ProfileService` carrega os registos académicos com
`AcademicRecordRepository.findByStudent_Id`. As associações `student` e
`courseUnit` são `@ManyToOne` (eager) e `CourseUnit.competencyWeights` é um
`@ElementCollection(fetch = EAGER)`. Com uma query derivada simples, o
Hibernate faz 1 select aos registos e depois um select adicional por cada
unidade curricular (com os respetivos pesos) e outro para o aluno. O número de
queries cresce linearmente com o número de registos do aluno (problema N+1).

## 2. Evidência (antes)

- Método: perfil `demo`, `SPRING_JPA_SHOW_SQL=true`, um pedido
  `GET /api/students/1/profile` (aluno DEMO001, com 6 registos académicos) e
  contagem das linhas `Hibernate: select` geradas só por esse pedido.
- Resultado: **13 selects** por pedido.

| Selects | Origem |
|---|---|
| 2 | `app_user` (autenticação) |
| 1 | `grouping_context` (política de acesso do docente) |
| 1 | `count(*)` em `student` (`existsById`) |
| 1 | `academic_record` |
| 1 | `student` |
| 6 | `course_unit` + pesos de competência, um por registo (N+1) |
| 1 | `test_session` |

## 3. Correção

- `AcademicRecordRepository.findByStudent_Id` passa a usar
  `@EntityGraph(attributePaths = {"student", "courseUnit", "courseUnit.competencyWeights"})`,
  carregando registos, aluno, unidades curriculares e pesos numa só query com
  joins.
- Novo teste `AcademicRepositoriesTest.loadsAcademicRecordsWithASingleQuery`
  (estatísticas do Hibernate) que garante 1 só statement ao carregar 5
  registos e aceder a aluno, UC e pesos.
- Sem alterações de API, de schema ou de comportamento funcional.

## 4. Medição (depois)

Mesmo método, mesmo aluno, mesmo perfil.

- Resultado: **6 selects** por pedido (de 13).
- Os selects de `academic_record`, `student` e `course_unit` (1 + 1 + 6 = 8)
  passaram a um único select com joins. Os restantes 5 não dependem desta
  correção e mantêm-se.

| | Antes | Depois |
|---|---|---|
| Selects por pedido (aluno com 6 registos) | 13 | 6 |
| Selects dependentes do nº de registos | 1 + 1 + 6 | 1 |

Antes o total crescia com o número de registos (com 12 registos seriam 19);
depois é constante (6), independentemente do número de registos.

## 5. Conclusão e limitações

A correção elimina o N+1 no carregamento dos registos académicos para o
perfil, reduzindo as queries de 13 para 6 no caso medido e tornando-as
independentes do número de registos.

Limitações:
- A evidência é o número de queries por pedido num único aluno, numa máquina
  local com dados de demonstração. Não foi medido o tempo de resposta antes e
  depois (JMeter), por isso não se afirma um ganho em milissegundos.
- Os restantes selects (autenticação, política de acesso, `count` e
  `test_session`) ficam por otimizar e podem ser tema de uma melhoria futura.
