# Checklist final dos entregáveis do Sprint 3

Correspondência entre o §16 do enunciado e a evidência no repositório.

## Produto

- [x] Aplicação StudyMatch completa (frontend e backend): [`README.md`](../README.md) e [`docs/readme-como-executar.md`](readme-como-executar.md).
- [x] Geração automática de grupos: `POST /api/grouping-contexts/{id}/generate` (tabela da API em [`docs/readme-como-executar.md`](readme-como-executar.md)) e ecrã de geração do docente.
- [x] Estratégia de matching implementada e documentada: [`docs/matching-strategy.md`](matching-strategy.md) e [ADR-005](decisions/ADR-005-matching.md).
- [x] Grupos guardados e consultáveis: histórico de gerações (`GET /api/grouping-contexts/{id}/generations`, `GET /api/generations/{id}`) e "Os meus grupos" para o estudante ([`docs/decisoes-sprint3.md`](decisoes-sprint3.md)).
- [x] Extensão de produto da equipa: papéis e permissões (estudante, docente e Serviços Académicos), com autorização por papel e por propriedade ([ADR-006](decisions/ADR-006-papeis.md)).

## Testes funcionais

- [x] Testes JUnit 5 atualizados: [`docs/testing/test-strategy.md`](testing/test-strategy.md).
- [x] Testes de regressão dos Sprints anteriores: [`docs/testing/regression-log.md`](testing/regression-log.md).

## Testes de integração

- [x] Coleção Postman exportada: [`postman/StudyMatch.postman_collection.json`](../postman/StudyMatch.postman_collection.json) e ambiente [`postman/StudyMatch-local.postman_environment.json`](../postman/StudyMatch-local.postman_environment.json).
- [x] Asserções automáticas no Postman: correr com `npx newman run` (comando em [`docs/testing/test-strategy.md`](testing/test-strategy.md)).
- [x] Workflow completo com vários pedidos: cinco testes da coleção, incluindo o workflow completo e a geração de grupos.

## Desempenho

- [x] Plano de teste JMeter: [`performance/studymatch-baseline.jmx`](../performance/studymatch-baseline.jmx).
- [x] Resultados da baseline: [`performance/results/`](../performance/results/) (`baseline.jtl`, `statistics.json`).
- [x] Resultados do teste de carga: [`performance/results/`](../performance/results/) (`load.jtl`, `statistics-load.json`).
- [x] Análise de média, mediana, p95, débito e taxa de erro: [`docs/performance/jmeter-report.md`](performance/jmeter-report.md).

## Métricas de qualidade

- [x] Relatório JaCoCo: [`docs/quality/final-jacoco.png`](quality/final-jacoco.png), medição final de 6 de dezembro.
- [x] Análise SonarQube: capturas em [`docs/quality/medicao-final.md`](quality/medicao-final.md), medição final de 6 de dezembro.
- [x] Cobertura de linhas e de ramos, complexidade ciclomática, linhas duplicadas e problemas de manutenibilidade: [`docs/quality/medicao-final.md`](quality/medicao-final.md), com a interpretação em [`docs/quality/quality-summary.md`](quality/quality-summary.md).
- [x] Métrica adicional escolhida pela equipa: pontuação de mutação (PIT), em [`docs/quality/quality-summary.md`](quality/quality-summary.md) e, com o código final, em [`docs/quality/medicao-final.md`](quality/medicao-final.md).

## Melhoria da qualidade

- [x] Melhoria 1 (manutenibilidade e design): [`docs/quality/improvement-1.md`](quality/improvement-1.md).
- [x] Melhoria 2 (desempenho): [`docs/quality/improvement-2.md`](quality/improvement-2.md).

## Segurança

- [x] Scan OWASP ZAP: [`docs/security/zap-report.md`](security/zap-report.md) e relatórios em `docs/security/zap/out/`.
- [x] Teste manual de segurança à API: [`docs/security/manual-tests.md`](security/manual-tests.md).
- [x] Análise dos resultados relevantes: [`docs/security/zap-report.md`](security/zap-report.md).

## Gestão do projeto

- [x] Issues: S3-01 a S3-44, todas com milestone "Sprint 3", label e responsável.
- [x] Branches: uma por issue, com `<tipo>/<n>-...` (desvios registados em [`docs/evidencias-participacao.md`](evidencias-participacao.md)).
- [x] Pull Requests: 95 integradas
- [x] Reviews: 93 das 95 PRs integradas têm aprovação de um membro que não o autor; as exceções (#48 e #57, de 10 de outubro de 2026) estão registadas em [`docs/evidencias-participacao.md`](evidencias-participacao.md).
- [x] Participação individual: [`docs/evidencias-participacao.md`](evidencias-participacao.md).

## Release final

- [x] Build reproduzível com Maven: [`docs/readme-como-executar.md`](readme-como-executar.md) (`./mvnw clean verify`, `npm ci && npm test && npm run build`).
- [x] Release `v1.0.0`: tag e GitHub Release publicadas a 6 de dezembro de 2026 ([v1.0.0](https://github.com/SoftwareQualityGroup3/studymatch-group3/releases/tag/v1.0.0)).
- [x] Release Notes: texto publicado na GitHub Release `v1.0.0` (funcionalidade, melhorias, limitações conhecidas e instruções de execução).
- [x] `CHANGELOG.md`: [`CHANGELOG.md`](../CHANGELOG.md).
