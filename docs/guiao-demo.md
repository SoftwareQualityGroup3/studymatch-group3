# Guião da demonstração final

Ordem dos 11 pontos. Antes de começar, ver a lista de preparação no fim.

## 1. Perfil
Entrar com `demo.sa` e abrir o `DEMO001` (Ana Ferreira, com 6 notas e 2 testes de nível): mostrar a tabela do perfil e o gráfico de radar. Abrir depois o `DEMO009` (Inês Carvalho, só com testes de Matemática e Programação e sem notas): as competências sem dados aparecem como "sem dados", sem ponto no radar, e nunca como 0.

## 2. Cold start
O dataset tem estudantes com percursos diferentes. Entrar com `demo009` (só testes, sem notas) e com `demo020` (estudante novo, sem notas nem testes) e abrir "Testes de nível" e "O meu perfil". Comparar com `demo001` (6 notas e 2 testes). Explicar que o teste de nível substituiu a autoavaliação de 1 a 5 e que o perfil combina notas e teste, com a confiança de cada pontuação. O teste de Programação precisa do Docker.

## 3. Grupos
Entrar com `demo.docente1`, abrir "Demo - turma completa (Docente 1)" (23 estudantes) e gerar grupos. Explicar a estratégia de matching ("Troca Justa e Resiliência", [ADR-005](decisions/ADR-005-matching.md) e `docs/matching-strategy.md`). Mostrar o planeador de tamanhos (4 ou 5), o radar de cada grupo, o mapa de ajuda e a resiliência com a explicação. O docente pode alterar os dados de entrada e pedir nova geração (ver "Alterar dados e gerar de novo").

## 4. Criatividade (papéis)
Papéis: estudante (`demo001`, vê "O meu perfil" e "Os meus grupos"), docente (`demo.docente1`, só vê os seus contextos) e Serviços Académicos (`demo.sa`). Mostrar o 403 do estudante em `/api/students` e o 200 do docente sem email (cenário D de `docs/readme-como-executar.md`). Usar um separador por papel (a sessão fica no `sessionStorage` do separador).

## 5. JUnit
Correr `./mvnw clean verify` em `backend/` e mostrar `BUILD SUCCESS`, o número de testes executados e o relatório do JaCoCo. Mostrar `docs/testing/regression-log.md` para explicar que os testes dos sprints anteriores continuam a passar.

## 6. Postman
Com o backend em perfil `demo`: `npx newman run postman/StudyMatch.postman_collection.json -e postman/StudyMatch-local.postman_environment.json`. Mostrar os cinco testes (sucesso, dados inválidos, persistência, workflow completo, geração de grupos) e que passam.

## 7. JMeter
Mostrar `docs/performance/jmeter-report.md`: baseline (1 utilizador, 20 pedidos) e carga (50 utilizadores, 5000 pedidos, 0% de erros), e a interpretação da diferença.

## 8. Métricas
Mostrar o JaCoCo e o SonarQube com os valores da medição final (linhas, ramos, complexidade, duplicação e manutenibilidade, mais a métrica da equipa). O problema de qualidade mais relevante é a complexidade cognitiva do `GroupOptimizer.applyBestSwap` (22, o método mais complexo do projeto), que a Melhoria 1 corrige (ponto 9).

## 9. Melhoria
- Melhoria 1: `GroupOptimizer.applyBestSwap` passou de complexidade cognitiva 22 para 1, sem mudar o comportamento.
- Melhoria 2: carregamento dos registos académicos de 13 para 6 consultas (N+1).
  Mostrar o antes e o depois de cada uma.

## 10. Segurança
OWASP ZAP (API e frontend, alertas analisados) e testes manuais da API (31 pedidos, 82 asserções, 0 falhas). O SonarQube assinala o `SecurityConfig` por ter o CSRF desativado: a decisão está justificada no ADR-006, porque a API é *stateless*, sem sessões nem cookies, e cada pedido leva o header `Authorization`. A ressalva (a autenticação Basic pode ser vulnerável se o browser guardar as credenciais) está em `docs/quality/README.md`: a resposta 401 não envia `WWW-Authenticate`, que é o que leva o browser a pedir e guardar credenciais.

## 11. Release
Mostrar a Release `v1.0.0` no GitHub e o `CHANGELOG.md`. Mostrar como o projeto se constrói e se executa: num clone limpo, `./mvnw clean test package` no backend, `npm ci && npm test && npm run build` no frontend, e o arranque descrito em `docs/readme-como-executar.md`.

## Alterar dados e gerar de novo
O docente pode pedir qualquer alteração aos dados de entrada. Três casos para mostrar:
1. Com `demo.docente1`, em "Contextos", criar um contexto novo com 11 estudantes: o contador avisa que não é possível formar grupos de 4 ou 5. Escolher 23 estudantes e gerar: a repartição é 5 + 5 + 5 + 4 + 4.
2. Com `demo.sa`, abrir o `DEMO014`, registar um resultado novo no histórico académico e ver o perfil mudar.
3. Com `demo.docente1`, gerar de novo no mesmo contexto: aparece uma nova geração no histórico.

## Preparação (antes de começar)
- Docker a correr, com a imagem do executor.
- Base `studymatch_demo` apagada e recriada, para os dados partirem do estado inicial.
- `SPRING_PROFILES_ACTIVE=demo ./mvnw spring-boot:run` e `npm run dev`.
- Três separadores já com sessão iniciada (estudante, docente, serviços).
- Terminais prontos para o `clean verify` e o `newman`.
