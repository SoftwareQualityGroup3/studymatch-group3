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
