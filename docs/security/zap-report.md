# Scan de segurança com OWASP ZAP (S3-37)

Um scan automático à API e ao frontend do StudyMatch, com a análise dos alertas.
Não é um teste de intrusão completo: o objetivo é mostrar que sabemos ler o resultado,
distinguir o que é real do que é falso positivo, e corrigir o que for preciso.

- **Ferramenta:** OWASP ZAP 2.17.1 (imagem `ghcr.io/zaproxy/zaproxy:stable`, em Docker)
- **Data:** 2 de dezembro de 2026
- **Alvo:** o backend em `localhost:8080` (contra a base de testes `studymatch_test`) e o
  frontend compilado, servido por `vite preview` em `localhost:4173`

## Resumo

| Alvo | Tipo de scan | Antes | Depois |
|---|---|---|---|
| API | ativo, autenticado como Serviços Académicos | 0 falhas, 4 avisos, 117 passam | 0 falhas, **2 avisos**, 118 passam |
| Frontend | passivo (baseline) | 0 falhas, 8 avisos, 60 passam | 0 falhas, **3 avisos**, 65 passam |

Nenhum alerta ficou por analisar. Dos avisos que sobram, todos têm justificação (ver abaixo).

## Como repetir

Os relatórios completos estão em [`zap/out/`](zap/out/). O login usado pelo ZAP é registado por ele
nos relatórios; o script **apaga a palavra-passe e o token** antes de os guardar.

**API** (com o backend a correr contra a base de testes e o `.env` carregado):

```bash
sh docs/security/zap/run-zap.sh
```

O ZAP lê [`zap/openapi.json`](zap/openapi.json), uma descrição dos endpoints escrita à mão (22 operações),
porque o backend não gera uma.

**Frontend** (com `npm run build` feito e `npm run preview -- --host --port 4173` a correr):

```bash
sh docs/security/zap/run-zap-frontend.sh depois
```

## API: análise dos alertas

### 1. Erro 500 em `POST /api/students` e `PUT /api/students/{id}` (real, corrigido)

- **O que significa:** o servidor respondeu 500 a um pedido, o que costuma indicar um erro não tratado.
- **Componente afetado:** `StudentService` (verificação `existsByNumber`) e `GlobalExceptionHandler`.
- **Causa:** corrida. Com pedidos simultâneos para o mesmo número de estudante, a verificação "já existe?"
  passa em todos, e só a restrição `UNIQUE` da base de dados trava os seguintes. Essa violação não era tratada.
- **Prova:** 8 `POST` em paralelo com o mesmo número davam **1× 201 e 7× 500**.
- **Correção:** o `GlobalExceptionHandler` passou a responder **409** a uma `DataIntegrityViolationException`,
  com uma mensagem genérica (nunca o SQL nem o nome da restrição). Cobre também utilizadores, notas e contextos,
  que têm o mesmo padrão.
- **Verificação:** os mesmos 8 pedidos dão agora **1× 201 e 7× 409**, e o 2.º scan já não tem nenhum 500.
  Teste novo: `GlobalExceptionHandlerTest`.
- **Compromisso aceite:** qualquer outra violação de restrição também passa a 409 em vez de 500.

### 2. SQL Injection em `POST /api/students`, campo `number` (falso positivo)

- **O que o ZAP viu:** enviou `number = 90003-2` (uma conta) e a resposta foi a mesma do pedido original.
  Concluiu que a base poderia estar a calcular `90003-2`. No 1.º scan tinha apontado o mesmo, ao ver um 500.
- **Porque não é real:** o valor nunca é concatenado em SQL. As consultas usam parâmetros (Spring Data JPA:
  métodos derivados e `@Query` com parâmetros nomeados).
- **Provas** (feitas no backend em execução):

| Teste | Resultado |
|---|---|
| `POST` com `number = "90003-2"` | 201, e o número guardado é o texto `90003-2` (não `90001`) |
| Repetir o pedido | 409: "Student number 90003-2 already exists" (o valor volta como texto) |
| Pesquisar com `' OR '1'='1`, `%'; DROP TABLE student; --` e `x" OR 1=1 --` | 200 com **0 resultados** (não devolve a tabela toda) |
| Depois disto | a tabela e os 30 estudantes continuam lá |

Os valores estranhos que o ZAP enviou (por exemplo `90001;get-help`) ficaram guardados como texto.

### 3. Cross-Origin-Resource-Policy em falta (real, baixo risco, corrigido)

- **O que significa:** é um cabeçalho que impede outros sites de carregar recursos da nossa API sem CORS
  (defesa contra ataques de canal lateral, como o Spectre).
- **Correção:** `Cross-Origin-Resource-Policy: same-origin` no `SecurityConfig`. Os pedidos `fetch` com CORS,
  que o frontend usa, não são afetados.
- **Verificação:** o alerta passou a PASS. Teste novo: `SecurityHeadersTest`, que também confirma que os
  cabeçalhos por omissão (`nosniff`, `X-Frame-Options`, `Cache-Control`) continuam presentes.

### 4. Authentication Credentials Captured (aceite)

- **O que significa:** o ZAP avisa que a API usa HTTP Basic: a palavra-passe viaja em cada pedido, só em base64.
  Quem observar o tráfego consegue lê-la.
- **É um problema real?** É uma limitação conhecida e documentada no [ADR-006](../decisions/ADR-006-papeis.md),
  não um defeito novo. O alerta só existe porque demos ao ZAP o cabeçalho de login para ele conseguir autenticar-se.
- **Mitigação:** em produção é obrigatório usar HTTPS. Alternativa futura: tokens (JWT), rejeitados neste
  sprint pelo custo (ADR-006).
- **Decisão:** risco aceite.

### 5. Alertas informativos

- **Client Error (404), 67 ocorrências:** são caminhos que o ZAP inventou para testar. Esperado.
- **Non-Storable Content:** diz que as respostas levam `Cache-Control: no-store`, o que é o desejável para
  dados de utilizadores.

## Frontend: análise dos alertas

Os cabeçalhos entram em [`frontend/vite.config.js`](../../frontend/vite.config.js). Os básicos
(`nosniff`, `X-Frame-Options`, `Referrer-Policy`) valem para `npm run dev` e `npm run preview`. As
políticas estritas valem só para o `preview`, que serve a aplicação compilada: no `npm run dev`
a política de conteúdo impediria o recarregamento automático, que usa scripts inline.

| Alerta (antes) | Veredicto | Correção |
|---|---|---|
| Missing Anti-clickjacking Header | real | `X-Frame-Options: DENY` e `frame-ancestors 'none'` |
| X-Content-Type-Options Header Missing | real | `X-Content-Type-Options: nosniff` |
| Content Security Policy (CSP) Header Not Set | real | CSP estrita: `default-src 'self'`, só scripts, estilos e ligações da própria origem |
| Permissions Policy Header Not Set | real, baixo | `Permissions-Policy`: câmara, microfone e localização recusados |
| Cross-Origin-Embedder-Policy Missing | real, baixo | `COOP: same-origin`, `COEP: require-corp` e `CORP: same-origin` (a aplicação não carrega nada de outras origens) |
| Information Disclosure - Suspicious Comments | falso positivo | ver abaixo |
| Storable but Non-Cacheable Content | informativo | ver abaixo |
| Modern Web Application | informativo | ver abaixo |

**O que ficou por corrigir, e porquê** (os 3 avisos do scan "depois"):

- **Suspicious Comments:** o ZAP encontrou palavras como "debug" ou "query" num comentário do ficheiro
  JavaScript compilado. Esse ficheiro é código das bibliotecas (React) empacotado; não é código nosso, e
  não há nada sensível nele.
- **Storable but Non-Cacheable Content:** descreve como o servidor de desenvolvimento trata a cache de
  ficheiros estáticos. Não é uma vulnerabilidade. Em produção a política de cache é do servidor web.
- **Modern Web Application:** só informa que a aplicação é uma SPA, o que é esperado.

## Limitações deste scan

- **Só se autenticou como Serviços Académicos.** O ZAP não testa se o docente ou o estudante acedem ao que
  não devem; isso está coberto pelos testes de papéis e permissões (S3-27).
- **A descrição da API foi escrita à mão** (`openapi.json`): se houver endpoints novos, tem de ser atualizada.
- **Poucos dados:** só 2 estudantes de demonstração criados pelo script (o dataset da S3-20 ainda não existe).
  Repetir o scan com o dataset dá mais superfície.
- **Ambiente de desenvolvimento, sem HTTPS.** Os alertas de HTTPS e de cabeçalhos de transporte
  (como `Strict-Transport-Security`) só fazem sentido em produção.
- **O frontend só teve scan passivo**, e foi feito ao `vite preview`, não a um servidor web de produção.
- **Dados de teste:** o scan ativo cria registos com lixo, por isso corre contra a base `studymatch_test`,
  que se recria depois.
