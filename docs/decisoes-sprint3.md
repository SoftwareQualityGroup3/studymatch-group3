# Decisões do Sprint 3

## S3-09: Alterações aos testes de controllers do Sprint 2

Com a introdução de autenticação (Spring Security, HTTP Basic), toda a API
passou a exigir autenticação, exceto `GET /api/health`. Os testes de controllers
do Sprint 2 (`AcademicRecordControllerTest`, `CourseUnitControllerTest`,
`SelfAssessmentControllerTest` e `HealthControllerTest`) usam `@WebMvcTest` e
falhavam com 401 (pedidos GET) e 403 (pedidos POST/PUT, por causa do CSRF por
omissão do Spring).

Alterações feitas, em cada um:

- `@Import(SecurityConfig.class)`: os testes usam as regras reais de segurança.
- `@WithMockUser` (exceto no `HealthControllerTest`, que valida que o health é público).
- `@MockitoBean AppUserRepository`, exigido pelo `UserDetailsService` do `SecurityConfig`.

**Nenhuma asserção nem comportamento esperado foi alterado.** Os testes
continuam a validar os mesmos códigos HTTP e o mesmo JSON de antes; apenas
passaram a correr num contexto autenticado. Resultado: 116 testes a passar.

A cobertura dos novos comportamentos (401, 403, papéis, criação de utilizadores
e utilizador inicial) fica em `UserControllerTest`, `UserServiceTest` e
`InitialAdminRunnerTest`.

## S3-16: Persistência e API de grupos

- Cada geração é imutável: gerar de novo cria outra e mantém o histórico.
- Cada grupo guarda em JSON os membros, os perfis e a explicação no momento da geração.
- O algoritmo está atrás da interface `GroupMatcher`. A implementação em uso é a `TrocaJustaGroupMatcher`
  (S3-15), que calcula os tamanhos com o `GroupSizePlanner` (S3-13) e forma os grupos com o `GroupOptimizer`.
- Um recurso inexistente responde 404; um recurso de outro docente responde 403.
- Em `GET /api/me/groups`, uma competência está coberta se pelo menos um membro tiver
  nível >= 12 e confiança >= 0,4. Não são devolvidos scores nem níveis individuais.

## S3-15: Algoritmo de matching

O matching está dividido em duas classes puras, sem BD nem Spring:

- `GroupEvaluator` avalia um grupo (Troca, Resiliência, Equilíbrio, Repetição, J e score 0–100) segundo `docs/matching-strategy.md`, sem arredondamentos intermédios. O score arredonda 0,5 para cima.
- `GroupOptimizer` recebe os estudantes, os tamanhos e a geração anterior. Distribui primeiro os estudantes sem evidência pelos grupos (no máximo ⌈k/g⌉ cada) e os restantes por nível médio em ziguezag. Depois faz a troca entre dois grupos que mais aumenta o J, e repete até nenhuma troca melhorar (ou 1000 passos).

**Determinismo:** os estudantes são ordenados por id e os desempates também; a mesma entrada, em qualquer ordem, dá os mesmos grupos. Os tamanhos podem vir em qualquer ordem.

**Limitação conhecida:** o algoritmo é uma procura local (subida de encosta). Não garante o óptimo global. No exemplo da ADR chega a J ≈ 0,569, acima da distribuição A (5/9).

`ScoreTerms` passa a guardar também o Equilíbrio, para o J ser reconstruível a partir dos termos guardados.

A explicação de cada grupo (mapa de ajuda, resiliência por competência, razões em texto e estudantes acolhidos) é calculada pelo `GroupExplainer` (S3-17), que o otimizador chama no fim, uma vez por grupo, e fica guardada no JSON da geração.

A `TrocaJustaGroupMatcher` liga o `GroupSizePlanner` ao `GroupOptimizer` e substitui a `SequentialGroupMatcher`, que foi removida.
