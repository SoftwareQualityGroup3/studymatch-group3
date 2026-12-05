# Segurança: testes manuais orientados à API (S3-38)

Testes de segurança feitos contra a API real, na pasta **Security** da coleção Postman
(`postman/StudyMatch.postman_collection.json`). Cada teste tem o formato Teste, Esperado, Observado e Conclusão.
O "Esperado" vem do [ADR-006](../decisions/ADR-006-papeis.md) (papéis e regras de acesso) e dos limites de validação dos DTOs.

- **Data:** 5 de dezembro de 2026
- **Ferramentas:** Newman, a linha de comandos do Postman (`npx --yes newman`)
- **Alvo:** o backend em `localhost:8080`, com o perfil `demo` (README, passo 8)
- **Utilizadores usados:** `demo.sa` (Serviços Académicos), `demo.docente2` (Docente) e `demo001` (Estudante); a palavra-passe pública do perfil demo

## Como repetir

Com o backend a correr com o perfil `demo`, na raiz do projeto (PowerShell):

```powershell
npx --yes newman run postman\StudyMatch.postman_collection.json --folder Security `
  --env-var baseUrl=http://localhost:8080 `
  --env-var saUsername=demo.sa --env-var saPassword=StudyMatchDemo1 `
  --env-var docenteUsername=demo.docente2 --env-var docentePassword=StudyMatchDemo1 `
  --env-var estudanteUsername=demo001 --env-var estudantePassword=StudyMatchDemo1
```

Cada pedido escreve uma linha `[SEC <id>] status=... body=...` com o que a API respondeu (é o "Observado") e as
asserções automáticas ficam a verde ou a vermelho. Correr sempre a pasta toda, por ordem: os pedidos `0.x` guardam os ids
usados pelos seguintes. Os testes B1, B2, B7 e C6 criam dados na base `studymatch_demo` (estudantes e utilizadores de teste),
o que é aceitável nesta base; para a limpar, apagar e voltar a criar a base (README, passo 8).

## Preparação

| ID | Teste | Esperado | Observado | Conclusão |
|---|---|---|---|---|
| 0.1 | Guarda o id do estudante do utilizador `estudanteUsername` (A) e de outro estudante demo (B) | 200 e os dois ids guardados. Não é um teste de segurança. | 200 com a lista de estudantes demo; ids A e B guardados. | Conforme o esperado. |
| 0.2 | Guarda o id dos contextos dos dois docentes demo | 200 e os dois contextos encontrados. Não é um teste de segurança. | 200 com os dois contextos demo (o do Docente 2 tem 8 estudantes). | Conforme o esperado. |

## A — Controlo de acesso (ADR-006)

| ID | Teste | Esperado | Observado | Conclusão |
|---|---|---|---|---|
| A1 | Sem credenciais, pede o estudante B | 401, corpo `fieldErrors.general` = "Authentication is required", sem detalhes internos | 401, `{"fieldErrors":{"general":"Authentication is required"}}` | Conforme o esperado. |
| A2 | Credenciais com palavra-passe errada | 401, mesmo corpo de A1, sem detalhes internos | 401, mesmo corpo de A1 | Conforme o esperado. |
| A3 | Controlo: o estudante A pede o seu próprio estudante | 200 e o estudante A (prova que o 403 seguinte não é um erro de autenticação) | 200 com os dados do estudante A (DEMO001) | Conforme o esperado. |
| A4 | O estudante A pede os dados do estudante B (id alterado) | 403, `fieldErrors.general` = "Access denied" (o ADR-006 manda responder 403 e não esconder com 404) | 403, `{"fieldErrors":{"general":"Access denied"}}` | Conforme o esperado. |
| A5 | O estudante A pede o perfil do estudante B | 403 | 403, `{"fieldErrors":{"general":"Access denied"}}` | Conforme o esperado. |
| A6 | O estudante A pede as notas do estudante B | 403 | 403, `{"fieldErrors":{"general":"Access denied"}}` | Conforme o esperado. |
| A7 | O docente cria um estudante | 403 (só Serviços Académicos criam estudantes) | 403, `{"fieldErrors":{"general":"Access denied"}}` | Conforme o esperado. |
| A8 | O estudante cria um estudante | 403 | 403, `{"fieldErrors":{"general":"Access denied"}}` | Conforme o esperado. |
| A9 | O docente cria um utilizador | 403 (só Serviços Académicos criam utilizadores) | 403, `{"fieldErrors":{"general":"Access denied"}}` | Conforme o esperado. |
| A10 | Controlo: o docente abre o seu próprio contexto | 200 | 200 com o contexto do Docente 2 | Conforme o esperado. |
| A11 | O docente abre o contexto de outro docente | 403 (só o dono ou Serviços Académicos) | 403, `{"fieldErrors":{"general":"Access denied"}}` | Conforme o esperado. |
| A12 | Serviços Académicos pedem os testes de nível de um estudante | 403 (os testes de nível são exclusivos do próprio estudante) | 403, `{"fieldErrors":{"general":"Access denied"}}` | Conforme o esperado. |
| A13 | O docente lista os estudantes | 200 e nenhum item tem o campo `email` | 200; os estudantes vêm sem o campo `email` | Conforme o esperado. |
| A14 | O docente pesquisa por parte de um email (`q=@example.com`) | 200 e lista vazia (o docente não pesquisa o email) | 200, `[]` | Conforme o esperado. |

## B — Texto malicioso e tamanhos

| ID | Teste | Esperado | Observado | Conclusão |
|---|---|---|---|---|
| B1 | Criar estudante com `<script>alert(1)</script>` no nome | 201; a API guarda e devolve o texto como dados, sem o alterar, com `Content-Type: application/json` e `X-Content-Type-Options: nosniff` | 201; o nome volta igual (`<script>alert(1)</script>`), JSON com `nosniff` | Conforme o esperado. A API não executa nem altera o texto; ver limitação 2. |
| B2 | Criar estudante com `x' OR 1=1 --` no nome | 201; o texto é guardado como valor, sem erro de SQL | 201; o nome volta igual (`x' OR 1=1 --`), sem erro de SQL | Conforme o esperado. |
| B3 | Pesquisa `q=' OR '1'='1' --` | 200 e lista vazia (o texto é um valor, não faz devolver todos os estudantes) | 200, `[]` | Conforme o esperado. |
| B4 | Nome com 151 caracteres | 400, `fieldErrors.name` indica o máximo de 150 | 400, `{"fieldErrors":{"name":"name must have at most 150 characters"}}` | Conforme o esperado. |
| B5 | Número de estudante com 21 caracteres | 400, `fieldErrors.number` indica o máximo de 20 | 400, `{"fieldErrors":{"number":"number must have at most 20 characters"}}` | Conforme o esperado. |
| B6 | Email com 256 caracteres | 400, `fieldErrors.email` indica o máximo de 255 | 400, `{"fieldErrors":{"email":"email must have at most 255 characters"}}` | Conforme o esperado. |
| B7 | Nome com 1 000 000 de caracteres | 400, `fieldErrors.name` indica o máximo de 150 (sem erro 500 nem falta de memória) | 400, `{"fieldErrors":{"name":"name must have at most 150 characters"}}` em cerca de 100 ms, sem erro 500 | Conforme o esperado. |
| B8 | Palavra-passe com 73 caracteres ao criar utilizador | 400, `fieldErrors.password` indica entre 8 e 72 | 400, `{"fieldErrors":{"password":"password must have between 8 and 72 characters"}}` | Conforme o esperado. |

## C — Erros e dados sensíveis

| ID | Teste | Esperado | Observado | Conclusão |
|---|---|---|---|---|
| C1 | Estudante que não existe | 404 sem stack trace, nomes de classes nem SQL | 404, `{"fieldErrors":{"id":"Student with id 999999999 was not found"}}` | Conforme o esperado. |
| C2 | JSON malformado | 400 sem stack trace, nomes de classes nem SQL | 400, no formato por defeito do Spring: `{"timestamp":...,"status":400,"error":"Bad Request","path":"/api/students"}` | Conforme o esperado (sem detalhes internos). Formato diferente do resto da API; ver limitação 1. |
| C3 | Id que não é um número (`/api/students/abc`) | 400 sem detalhes internos | 1.ª corrida: 400 com `{"fieldErrors":{"general":"For input string: \"abc\""}}`. Depois da correção: 400 com `{"fieldErrors":{"id":"Invalid value"}}`. | Falha menor, corrigida (ver "Falhas encontradas"). |
| C4 | Endereço que não existe (`/api/nao-existe`) | 404 sem detalhes internos | 404, no formato por defeito do Spring: `{"timestamp":...,"status":404,"error":"Not Found","path":"/api/nao-existe"}` | Conforme o esperado (sem detalhes internos). Formato diferente do resto da API; ver limitação 1. |
| C5 | `GET /api/me` | 200 só com `id`, `username`, `role` e `studentId` (sem palavra-passe nem hash) | 200, `{"id":1,"username":"demo.sa","role":"SERVICOS_ACADEMICOS","studentId":null}` | Conforme o esperado. |
| C6 | Criar um utilizador | 201 só com `id`, `username`, `role` e `studentId`; a palavra-passe enviada não aparece na resposta | 201, só com `id`, `username`, `role` e `studentId` | Conforme o esperado. |
| C7 | Criar um utilizador com um username que já existe | 409 sem detalhes internos | 409, `{"fieldErrors":{"username":"Username demo.sa already exists"}}` | Conforme o esperado. |

## Falhas encontradas e correções

**Resultado: 31 pedidos e 82 asserções, 0 falhas na corrida final.** Na primeira corrida, as asserções passaram todas, mas a leitura da resposta do C3 mostrou uma falha:

- **C3 (`GET /api/students/abc`):** o código era 400, como esperado, mas o corpo trazia a mensagem interna do Java (`For input string: "abc"`). Não era um stack trace, mas é um detalhe interno que não devia chegar ao cliente. O tratador de `IllegalArgumentException` devolvia a mensagem da exceção tal como estava.
- **Correção:** novo tratador de `MethodArgumentTypeMismatchException` no `GlobalExceptionHandler`, com mensagem fixa (`fieldErrors.id = "Invalid value"`), e um teste unitário em `GlobalExceptionHandlerTest`.
- **Para não voltar a acontecer:** as asserções do Postman passaram a falhar se a resposta tiver "For input string", `NumberFormat`, "Failed to convert" ou `MethodArgumentTypeMismatch`. Com a correção, o C3 devolve `{"fieldErrors":{"id":"Invalid value"}}` e a corrida final passou.

## Limitações conhecidas

1. **Erros fora do formato da API.** O JSON malformado (C2) e os endereços que não existem (C4) respondem no formato por defeito do Spring (`timestamp`, `status`, `error`, `path`) e não em `fieldErrors`. Não expõe nada, mas é inconsistente com o resto da API.
2. **Texto malicioso guardado tal como foi enviado (B1).** A API não filtra nem altera o texto (por exemplo `<script>`); devolve-o como JSON com `nosniff`. A proteção contra XSS depende de o frontend o mostrar como texto: na `main` (4050ce6) o frontend não usa `dangerouslySetInnerHTML` nem `innerHTML`.
3. **Curingas na pesquisa (leitura do código, não testado).** Em `q`, os caracteres `%` e `_` funcionam como curingas do `LIKE`. Não é uma injeção de SQL (o valor vai como parâmetro, ver B3) e não dá acesso a mais dados, porque só Serviços Académicos e Docentes pesquisam e já podem listar todos os estudantes.
4. **Email visível ao docente no detalhe (leitura do código, não testado).** O ADR-006 manda esconder o email ao docente na lista (testado em A13 e A14), mas `GET /api/students/{id}` devolve o email a um docente para os estudantes dos seus contextos. O ADR só define a regra para a lista; fica para a equipa decidir se o detalhe também o deve esconder.
5. **Fora do âmbito destes testes:** limite de tentativas de login (HTTP Basic), HTTPS, pedidos muito acima de 1 MB e testes com muitos utilizadores em simultâneo.
6. **Dados de teste.** B1, B2, B7 e C6 criam estudantes e utilizadores na base `studymatch_demo`; é uma base de demonstração, e pode ser recriada (README, passo 8).

