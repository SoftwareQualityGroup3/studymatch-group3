# Estratégia de testes

## Objetivo

Manter testes que protejam comportamentos existentes, detetem regressões e tornem explícitas as regras do domínio. Não apagar nem desativar testes sem justificação; registar alterações no `docs/testing/regression-log.md`, conforme será criado em S3-28.

## Que tipo de teste usar

- **Domínio:** testar regras, limites, validação e normalização sem Spring ou base de dados.
- **Serviço:** testar regras e resultados com dependências simuladas; verificar também as interações relevantes com `verify` ou `ArgumentCaptor`.
- **Controller/API:** usar `@WebMvcTest` e `MockMvc`; verificar status HTTP, corpo JSON, validação, erros e casos vazios, mantendo o serviço simulado.
- **Persistência:** usar `@DataJpaTest` para consultas e restrições da base de dados.
- **Integração:** usar `@SpringBootTest` quando for importante verificar um fluxo que atravesse várias camadas.
- **Frontend:** usar Vitest e Testing Library; simular a API na fronteira e testar o que a pessoa vê e faz, incluindo estados de carregamento, vazio e erro quando aplicável.

## Convenções

- Organizar cada teste em **Arrange–Act–Assert**: preparar, executar e verificar.
- Testar um comportamento por teste e usar nomes que descrevam o resultado esperado.
- Verificar valores concretos, não apenas que “não lança exceção”.
- Parametrizar limites e entradas equivalentes com `@ParameterizedTest` ou `it.each`.
- Em testes de UI, preferir consultas acessíveis como `getByRole` e `getByLabelText`; usar interações do utilizador em vez de testar detalhes internos do componente.
- Não depender da ordem dos testes nem de serviços externos.

## Executar os testes

```bash
cd backend
./mvnw test

cd ../frontend
npm test
```

### Testes de API (Postman)

A coleção `postman/StudyMatch.postman_collection.json` e o ambiente `postman/StudyMatch-local.postman_environment.json` testam a API com o backend a correr em `http://localhost:8080`. Correr a partir da raiz do repositório:

```bash
npx newman run postman/StudyMatch.postman_collection.json \
  -e postman/StudyMatch-local.postman_environment.json \
  --env-var "saPassword=$ADMIN_PASSWORD"
```

A password não fica no repositório; é passada no comando a partir do `ADMIN_PASSWORD` do `.env`.

#### Fluxo completo e geração de grupos (S3-30)

As pastas 4 e 5 da coleção testam o fluxo inteiro até aos grupos: criam 9 estudantes, lançam notas, leem os perfis, criam um contexto (docente), geram os grupos e comparam o `GET` com a geração. Verificam que cada estudante aparece uma só vez, que os grupos têm 4 ou 5 estudantes e que 7 estudantes dão 422 com a mensagem do erro. Precisam de um utilizador docente, por isso correm com o perfil `demo` (README, passo 8) e os utilizadores demo. Para correr a coleção completa (PowerShell):

```powershell
npx --yes newman run postman\StudyMatch.postman_collection.json `
  --env-var baseUrl=http://localhost:8080 `
  --env-var saUsername=demo.sa --env-var saPassword=StudyMatchDemo1 `
  --env-var docenteUsername=demo.docente2 --env-var docentePassword=StudyMatchDemo1 `
  --env-var estudanteUsername=demo001 --env-var estudantePassword=StudyMatchDemo1
```

Cada corrida usa números e nomes novos (levam a hora da corrida), por isso a coleção pode correr várias vezes seguidas sem falhar. A API não tem pedidos de apagar; para limpar os dados de teste da base demo, correr `postman/cleanup-s3-30.sql` (instruções no próprio ficheiro). Só apaga dados com os prefixos da coleção e não toca nos estudantes e utilizadores demo.

## Inventário revisto nesta etapa

| Ficheiro | Cobertura revista |
|---|---|
| `backend/src/test/java/pt/studymatch/service/CourseUnitServiceTest.java` | Ordenação, pesos, UC sem competências e lista vazia. |
| `backend/src/test/java/pt/studymatch/controller/CourseUnitControllerTest.java` | Resposta com dados e resposta vazia do endpoint. |
| `backend/src/test/java/pt/studymatch/domain/CourseUnitTest.java` | Regras e limites dos pesos; normalização do código e nome. |
| `backend/src/test/java/pt/studymatch/domain/AcademicRecordTest.java` | Limites da nota, semestre inválido e normalização da nota. |
| `backend/src/test/java/pt/studymatch/service/AcademicRecordServiceTest.java` | Criação, erros, lista vazia e dados enviados ao repositório. |
| `backend/src/test/java/pt/studymatch/controller/AcademicRecordControllerTest.java` | Respostas HTTP, JSON malformado e lista vazia. |
| `frontend/src/components/AcademicHistorySection.test.jsx` | Loading, erro, vazio, criação, conflito e erro de validação. |

> Inventário parcial: falta rever os restantes ficheiros de teste. Os testes de autoavaliação ficam excluídos porque serão substituídos na S3-24.
