# Changelog

Todas as alterações relevantes do StudyMatch ficam registadas neste ficheiro, por Sprint.
O formato segue o [Keep a Changelog](https://keepachangelog.com/) e as versões seguem o [Versionamento Semântico](https://semver.org/lang/pt-BR/).

## [1.0.0] - 2026-12-06

Primeira versão completa do StudyMatch: identidade e trajetória académica dos estudantes, perfil de competências com testes de nível, autenticação por papel, contextos de agrupamento e formação de grupos explicável, com testes, medições de qualidade e de desempenho, análise de segurança e acessibilidade.

### Sprint 3 (até 5 de dezembro de 2026)

#### Adicionado
- **Testes de nível por competência** (S3-01 a S3-04): substituem a autoavaliação de 1 a 5 do Sprint 2. Há bancos de perguntas de Matemática, Bases de Dados e Engenharia de Software (S3-05 a S3-07) e um teste de Programação em que o código do estudante corre num contentor Docker isolado (S3-08, [`docs/security/code-runner.md`](docs/security/code-runner.md)). O perfil passa a combinar as notas com o teste de nível e indica a confiança de cada pontuação (S3-03).
- **Autenticação e papéis** (S3-09 a S3-11): login com três papéis (estudante, docente e Serviços Académicos), autorização por papel e por propriedade, e menus e páginas diferentes por papel ([ADR-006](docs/decisions/ADR-006-papeis.md)).
- **Contextos de agrupamento** (S3-12, S3-13 e S3-18): o docente cria um contexto, escolhe os estudantes elegíveis e o planeador reparte-os em grupos de 4 ou 5.
- **Formação de grupos "Troca Justa e Resiliência"** (S3-14 a S3-17 e S3-19): algoritmo de matching documentado no [ADR-005](docs/decisions/ADR-005-matching.md), com persistência e histórico de gerações, explicação de cada grupo (mapa de ajuda, resiliência e razões) e ecrãs para gerar e ver os grupos. Cada estudante consulta o seu grupo em "Os meus grupos".
- **Dataset de demonstração** (S3-20): perfil Spring `demo` com dados fictícios para a demonstração, o Postman, o JMeter e o ZAP.
- **Build reproduzível e instruções de execução** (S3-39): README do Sprint 3 e guia de execução atualizados (pré-requisitos, `.env` com o utilizador inicial, Docker para o executor, perfil `demo` e cenários de demonstração, [`docs/readme-como-executar.md`](docs/readme-como-executar.md)).
- **Design system e redesenho de todas as páginas** (S3-42 e S3-43): estilos e componentes comuns, gráfico de radar em SVG para as quatro competências, no perfil e nos cartões de grupo ([`docs/design-system.md`](docs/design-system.md)).
- **Preparação da demonstração final** (S3-41): Definition of Done do Sprint 3, guião da demonstração com os 11 pontos, checklist dos entregáveis e evidência de participação por membro ([`docs/guiao-demo.md`](docs/guiao-demo.md), [`docs/checklist-entregaveis-sprint3.md`](docs/checklist-entregaveis-sprint3.md), [`docs/evidencias-participacao.md`](docs/evidencias-participacao.md)).
- **Acessibilidade** (S3-44): título por página, link para saltar o menu, anúncio da mudança de página, avisos de carregamento e do tempo do teste para leitores de ecrã. Lighthouse 100 e axe sem violações em todas as páginas ([`docs/quality/accessibility.md`](docs/quality/accessibility.md)).

#### Testes e qualidade
- Testes automáticos novos de estudante, perfil, cold start, contexto de agrupamento, matching, persistência, explicação, papéis e permissões (S3-21 a S3-27), mais a regressão dos Sprints anteriores com o registo das alterações aos testes (S3-28, [`docs/testing/regression-log.md`](docs/testing/regression-log.md)). Estratégia em [`docs/testing/test-strategy.md`](docs/testing/test-strategy.md).
- Coleção Postman com cinco testes: sucesso, dados inválidos, persistência, workflow completo e geração de grupos (S3-29 e S3-30).
- Desempenho com JMeter: baseline e teste de carga, que fez 5000 pedidos sem nenhum erro (S3-31 e S3-32, [`docs/performance/jmeter-report.md`](docs/performance/jmeter-report.md)).
- Cobertura, SonarQube e mutação (JaCoCo, SonarQube e PIT) com resumo de qualidade e métrica adicional (S3-33 e S3-34, [`docs/quality/`](docs/quality/README.md)), e medição final com o código do Sprint 3: cobertura de linhas 83,3%, de ramos 80,6%, pontuação de mutação 81,1% e quality gate aprovado ([`docs/quality/medicao-final.md`](docs/quality/medicao-final.md)).
- **Melhoria 1** (S3-35): o `GroupOptimizer.applyBestSwap` passou de complexidade cognitiva 22 para 1, sem alterar o comportamento ([`docs/quality/improvement-1.md`](docs/quality/improvement-1.md)).
- **Melhoria 2** (S3-36): o carregamento dos registos académicos passou de 13 para 6 consultas à base de dados, ao evitar o problema N+1 ([`docs/quality/improvement-2.md`](docs/quality/improvement-2.md)).

#### Segurança
- Scan automático com OWASP ZAP à API e ao frontend, com todos os alertas analisados (S3-37, [`docs/security/zap-report.md`](docs/security/zap-report.md)).
- Testes manuais orientados à API: controlo de acesso, texto malicioso e erros sem dados sensíveis, com 31 pedidos e 82 asserções sem falhas na corrida final (S3-38, [`docs/security/manual-tests.md`](docs/security/manual-tests.md)).
- Cabeçalhos de segurança no servidor do frontend e palavras-passe guardadas com BCrypt.

### Sprint 2 (até 19 de outubro de 2026)

#### Adicionado
- **Estudantes** (S2-01 a S2-03): modelo, API de criação, consulta e atualização, e ecrãs de lista, criação e edição.
- **Histórico académico** (S2-04 a S2-06): unidades curriculares e resultados por ano letivo e semestre, com ecrã do estudante.
- **Perfil de competências** (S2-07 a S2-09): cálculo da pontuação académica (0 a 20), endpoint, atualização com novos resultados e ecrã do perfil.
- **Cold start** (S2-10 e S2-11): autoavaliação de 1 a 5 por competência, cuja influência diminui à medida que surgem notas, com API e ecrã de onboarding.
- **Pesquisa e filtro de estudantes** (S2-12): pesquisa por texto e filtro por curso.

#### Testes e documentação
- Testes unitários de estudante, histórico académico, cálculo do perfil e cold start (S2-13 a S2-15).
- Build reproduzível e instruções de execução (S2-16) e documentação das decisões de design ([`docs/decisoes-sprint2.md`](docs/decisoes-sprint2.md), S2-17).

### Sprint 1 (até 11 de outubro de 2026)

#### Adicionado
- **Fundação do repositório** (#3 a #5, #24 a #27): setup do GitHub, board, labels e marcos, workflow de Pull Requests, convenção de branching, convenções de código, estrutura de pacotes, Definition of Done e revisão substantiva em PR.
- **Casos de uso e modelo** (#7 a #17): identidade do estudante, trajetória académica, competências, perfil, cold start e contexto de agrupamento, mais duas propostas de valor acrescentado, o modelo de domínio e o diagrama de classes UML ([`docs/use-cases/`](docs/use-cases/README.md), [`docs/domain-model.md`](docs/domain-model.md)).
- **Arquitetura e stack** (#6 e #18): seleção e justificação da stack e arquitetura inicial em camadas ([`docs/tech-stack.md`](docs/tech-stack.md), [`docs/architecture.md`](docs/architecture.md)).
- **Aplicação inicial** (#19 a #23): frontend (React e Vite), backend (Java e Spring Boot), persistência com MySQL e Flyway, endpoint de health-check e a primeira integração vertical entre o frontend e o backend.
- **README** com o contexto do produto e as instruções de setup (#29).

## Limitações conhecidas

- Os grupos têm sempre 4 ou 5 estudantes. Com um número de estudantes que não se reparte assim (3, 6, 7 ou 11, ou menos de 4), a geração é recusada e o ecrã avisa.
- A autenticação é HTTP Basic, sem recuperação nem alteração de palavra-passe.
- O docente tem acesso por contexto de agrupamento e não por unidade curricular.
- O algoritmo de matching é uma procura local: não garante o óptimo global ([ADR-005](docs/decisions/ADR-005-matching.md)).
- O teste de Programação precisa do Docker. Sem ele, o teste responde 503 e o resto da aplicação funciona.

[1.0.0]: https://github.com/SoftwareQualityGroup3/studymatch-group3/releases/tag/v1.0.0
