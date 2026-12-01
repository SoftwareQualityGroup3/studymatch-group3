# Testes afetados pela descontinuação da autoavaliação

Lista pedida na S3-02 (#111) para ser usada na S3-28.

A autoavaliação de 1 a 5 foi marcada como `@Deprecated`, mas continua a funcionar.
Estes testes continuam a passar e terão de ser revistos quando ela deixar de ser usada.

## Backend (`backend/src/test/java/pt/studymatch/`)

| Teste | O que verifica |
|---|---|
| `controller/SelfAssessmentControllerTest` | Endpoints da autoavaliação |
| `service/SelfAssessmentServiceTest` | Gravar e consultar a autoavaliação |
| `domain/SelfAssessmentTest` | Regras do valor de 1 a 5 |
| `service/ColdStartCalculatorTest` | Cálculo do cold start com autoavaliação |
| `service/ProfileCalculatorColdStartTest` | Perfil de quem ainda não tem notas |

## Frontend (`frontend/src/`)

| Teste | O que verifica |
|---|---|
| `components/SelfAssessmentSection.test.jsx` | Formulário da autoavaliação |
| `components/ProfileSection.test.jsx` | Apresentação do perfil |
| `pages/StudentDetailPage.test.jsx` | Página do estudante |
| `api/students.test.js` | Chamadas à API |
