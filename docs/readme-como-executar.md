## Como executar

Guia detalhado para compilar, testar e correr o StudyMatch. O resumo rápido está no [`README.md`](../README.md); os comandos aqui são os mesmos.

A aplicação cobre a cadeia **Frontend → API → Serviço → Repositório → MySQL**. Os estudantes, o histórico académico, os utilizadores, os testes de nível, os contextos e as gerações de grupos ficam guardados na base de dados; o perfil é calculado quando é pedido. A API exige autenticação (HTTP Basic) em tudo menos em `GET /api/health`.

### Pré-requisitos

| Ferramenta | Versão |
|------------|--------|
| Java (JDK) | 21 |
| Node.js | 20 ou superior |
| MySQL Community Server | 8.4 LTS (serviço a correr em `localhost:3306`) |
| Docker (Docker Desktop ou Docker Engine) | Só para o teste de Programação (opcional) |

O backend usa o Maven Wrapper (`backend/mvnw`), por isso não é preciso instalar o Maven. Na primeira execução o wrapper descarrega o Maven, e o Maven descarrega as dependências, pelo que é necessária ligação à internet.

### 1. Base de dados

Criar as bases de dados e o utilizador seguindo [`database-setup.md`](database-setup.md). Em resumo, como `root`:

```sql
CREATE DATABASE IF NOT EXISTS studymatch CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS studymatch_test CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER IF NOT EXISTS 'studymatch'@'localhost' IDENTIFIED BY '<password>';
GRANT ALL PRIVILEGES ON studymatch.* TO 'studymatch'@'localhost';
GRANT ALL PRIVILEGES ON studymatch_test.* TO 'studymatch'@'localhost';
FLUSH PRIVILEGES;
```

`studymatch` é a base de desenvolvimento e `studymatch_test` é a dos testes. A password nunca se escreve no repositório.

### 2. Variáveis de ambiente

Na raiz do projeto:

```bash
cp .env.example .env
```

Editar o `.env` e definir:

- `DB_PASSWORD`: a password do utilizador `studymatch` da base de dados;
- `ADMIN_USERNAME` e `ADMIN_PASSWORD`: o utilizador inicial de Serviços Académicos. É criado no arranque do backend se ainda não existir nenhum utilizador desse papel. Sem estas variáveis, e sem o perfil `demo`, ninguém consegue entrar e criar utilizadores.

O ficheiro `.env` nunca deve ser commitado (está no `.gitignore`).

### 3. Carregar as variáveis no terminal

Na raiz do projeto, no mesmo terminal onde vai correr o backend e os testes.

**Linux / macOS / Git Bash**

```bash
set -a; source .env; set +a
```

**Windows PowerShell**

```powershell
Get-Content .env | ForEach-Object {
    if ($_ -match '^\s*([^#=]+)=(.*)$') {
        Set-Item -Path "Env:$($matches[1].Trim())" -Value $matches[2].Trim()
    }
}
```

O `application.properties` também tenta importar `../.env` quando o backend arranca a partir de `backend/`, mas carregar as variáveis no terminal funciona sempre e tem prioridade sobre o ficheiro. No IntelliJ, definir as variáveis em **Run → Edit Configurations** (ver [`database-setup.md`](database-setup.md)).

### 4. Build e testes do backend

O `StudyMatchApplicationTest` precisa de base de dados, por isso o build corre contra `studymatch_test`.

**Linux / macOS / Git Bash**

```bash
cd backend
DB_NAME=studymatch_test ./mvnw clean verify
```

**Windows PowerShell**

```powershell
cd backend
$env:DB_NAME = "studymatch_test"
.\mvnw.cmd clean verify
$env:DB_NAME = "studymatch"
```

O comando resolve as dependências, compila, executa os testes unitários (JUnit 5) e produz o artefacto:

```text
backend/target/studymatch-backend-0.0.1-SNAPSHOT.jar
```

Só o `StudyMatchApplicationTest` precisa de MySQL; os restantes testes do backend são unitários e correm sem base de dados.

### 5. Backend (terminal 1)

Com as variáveis carregadas e `DB_NAME=studymatch`:

```bash
cd backend
./mvnw spring-boot:run          # Windows: .\mvnw.cmd spring-boot:run
```

No primeiro arranque, o Flyway aplica as migrações `V1` a `V11` (estudantes, unidades curriculares, utilizadores, contextos de agrupamento, testes de nível, problemas de Programação e gerações de grupos). O backend fica em `http://localhost:8080`.

Alternativa, usando o artefacto do passo 4 (a partir de `backend/`):

```bash
java -jar target/studymatch-backend-0.0.1-SNAPSHOT.jar
```

Verificar:

```bash
curl -i http://localhost:8080/api/health
```

Resposta esperada (`200`):

```json
{ "status": "UP", "database": "UP" }
```

Os restantes endpoints pedem credenciais. Para confirmar o utilizador inicial (trocar `admin` e `<password>` pelo `ADMIN_USERNAME` e `ADMIN_PASSWORD`):

```bash
curl -u admin:<password> http://localhost:8080/api/me
```

### 5.1. Executor de código (Docker, opcional)

O teste de Programação corre o código do estudante num contentor Docker descartável. Com o Docker a correr, construir a imagem uma vez, na raiz do projeto:

```bash
docker build -t studymatch-executor executor
```

Sem o Docker ou sem a imagem, o backend responde `503` ao teste de Programação e os restantes testes de nível funcionam normalmente. O `clean verify` não precisa do Docker. Mais detalhe em [`security/code-runner.md`](security/code-runner.md).

### 6. Frontend (terminal 2)

```bash
cd frontend
npm ci
npm run dev
```

Abrir <http://localhost:5173>. O Vite redireciona `/api` para `localhost:8080`.

A aplicação abre no ecrã de **Entrar**. Com o utilizador inicial (Serviços Académicos) o menu mostra "Estudantes" e "Novo utilizador", e é aí que se criam os utilizadores Docente e Estudante. A sessão fica só no `sessionStorage` do separador.

Testes e build do frontend:

```bash
npm test
npm run build
```

### 7. Dados de demonstração e cenários do Sprint 3

O perfil `demo` carrega dados fictícios (23 estudantes, utilizadores de cada papel e dois contextos de agrupamento) numa base própria, `studymatch_demo`. Criar a base uma vez, como `root`:

```sql
CREATE DATABASE IF NOT EXISTS studymatch_demo CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
GRANT ALL PRIVILEGES ON studymatch_demo.* TO 'studymatch'@'localhost';
FLUSH PRIVILEGES;
```

Arrancar o backend com o perfil `demo` (variáveis carregadas, passo 3).

**Linux / macOS / Git Bash**

```bash
cd backend
SPRING_PROFILES_ACTIVE=demo ./mvnw spring-boot:run
```

**Windows PowerShell**

```powershell
cd backend
$env:SPRING_PROFILES_ACTIVE = "demo"
.\mvnw.cmd spring-boot:run
Remove-Item Env:SPRING_PROFILES_ACTIVE   # depois de parar o backend
```

No primeiro arranque os dados são criados; nos seguintes não se repetem. Para recomeçar, apagar e voltar a criar a base `studymatch_demo`. Todos os utilizadores têm a palavra-passe `StudyMatchDemo1` (pública: usar só em desenvolvimento):

| Papel | Utilizador |
|-------|------------|
| Serviços Académicos | `demo.sa` |
| Docente 1 | `demo.docente1` |
| Docente 2 | `demo.docente2` |
| Estudante (um por estudante, `DEMO001` a `DEMO023`) | `demo001` a `demo023` |

Com o backend e o frontend a correr, os cenários para mostrar no Sprint Review:

**Cenário A: o docente forma grupos**

1. Entrar com `demo.docente1`. O menu mostra "Estudantes" e "Contextos".
2. Em **Contextos** aparecem "Demo - turma completa (Docente 1)", com os 23 estudantes. O contexto do Docente 2 não aparece: cada docente só vê os seus.
3. Abrir **Gerar grupos** no contexto e gerar. Os 23 estudantes dão grupos de 5, 5, 5, 4 e 4. Cada grupo mostra o score, a ajuda entre membros, a resiliência por competência e as razões.
4. Voltar a gerar cria outra geração e mantém o histórico.

**Cenário B: o docente cria um contexto**

1. Em **Contextos**, escolher **Novo contexto**, dar um nome e escolher estudantes na tabela (há pesquisa por texto e "Selecionar todos").
2. O contador de selecionados avisa logo quando o número não permite grupos de 4 ou 5 (menos de 4, 6, 7 ou 11).

**Cenário C: o estudante**

1. Entrar com `demo001`. O menu mostra "O meu perfil", "Testes de nível" e "Os meus grupos".
2. O perfil mostra a pontuação por competência, as evidências e a origem. Os estudantes sem notas nem teste mostram "Sem dados".
3. Em **Testes de nível** fazem-se os testes. O de Programação precisa do Docker (passo 5.1).
4. Depois de o docente gerar grupos, **Os meus grupos** mostra o grupo do estudante.

**Cenário D: Serviços Académicos e permissões**

1. Entrar com `demo.sa`. O menu mostra "Estudantes" e "Novo utilizador"; daí criam-se utilizadores e estudantes.
2. Na linha de comandos, as regras de acesso vêem-se nos códigos HTTP:

```bash
curl -i http://localhost:8080/api/students                                      # 401, sem credenciais
curl -i -u demo001:StudyMatchDemo1 http://localhost:8080/api/students           # 403, o estudante não lista estudantes
curl -i -u demo.docente1:StudyMatchDemo1 http://localhost:8080/api/students     # 200, sem o email
```

**Cenário E: testes e build**

```bash
cd backend && DB_NAME=studymatch_test ./mvnw clean verify
cd frontend && npm test && npm run build
```

### Endpoints principais

Tudo exige autenticação (HTTP Basic), exceto `GET /api/health`. A coluna "Quem" resume as regras; o detalhe está no [ADR-006](decisions/ADR-006-papeis.md).

| Método | Caminho | Função | Quem |
|--------|---------|--------|------|
| `GET` | `/api/health` | Estado da aplicação e da base de dados | Público |
| `GET` | `/api/me` | Utilizador autenticado | Qualquer papel |
| `POST` | `/api/users` | Criar utilizador | Serviços Académicos |
| `POST`, `GET` | `/api/students` | Criar estudante; listar, com pesquisa e filtro opcionais | Criar: Serviços Académicos. Listar: Serviços Académicos e Docente (sem email) |
| `GET`, `PUT` | `/api/students/{id}` | Consultar e atualizar estudante | Consultar: conforme o ADR-006. Atualizar: Serviços Académicos |
| `GET` | `/api/students/{id}/profile` | Perfil de competências calculado | Conforme o ADR-006 |
| `POST`, `GET` | `/api/students/{id}/records` | Registar e listar notas | Registar: Serviços Académicos. Listar: Serviços Académicos e o próprio estudante |
| `GET`, `POST`, `PUT` | `/api/students/{id}/tests/...` | Testes de nível: resultados, começar, responder, enviar código | Só o próprio estudante |
| `GET` | `/api/course-units` | Listar unidades curriculares | Qualquer papel autenticado |
| `POST`, `GET` | `/api/grouping-contexts` | Criar contexto; listar os contextos | Criar: Docente. Listar: Docente (os seus) e Serviços Académicos |
| `GET`, `PUT` | `/api/grouping-contexts/{id}`, `/{id}/students` | Consultar o contexto; substituir os estudantes | Consultar: Serviços Académicos e o docente dono. Substituir: o docente dono |
| `POST`, `GET` | `/api/grouping-contexts/{id}/generate`, `/{id}/generations` | Gerar grupos; listar as gerações | Gerar: o docente dono. Listar: Serviços Académicos e o docente dono |
| `GET` | `/api/generations/{id}` | Uma geração, com a explicação de cada grupo | Serviços Académicos e o docente dono |
| `GET` | `/api/me/groups` | Os grupos do estudante autenticado | Estudante |
| `PUT`, `GET` | `/api/students/{id}/self-assessment` | Autoavaliação (endpoint antigo, marcado como obsoleto) | Guardar: o próprio estudante. Consultar: Serviços Académicos e o próprio estudante |

### Problemas comuns

| Sintoma | Causa provável |
|---------|----------------|
| `Could not resolve placeholder 'DB_USER'` | Variáveis não carregadas no terminal (passo 3) |
| `Can't connect to MySQL server` | Serviço MySQL parado |
| `Access denied for user` | Utilizador ou password incorretos |
| `Unknown database 'studymatch'` ou `'studymatch_test'` | Base de dados ainda não criada |
| `StudyMatchApplicationTest` falha | MySQL parado, variáveis em falta ou `DB_NAME` incorreto; é o único teste que usa a base de dados |
| `Permission denied` ao correr `./mvnw` | Falta a permissão de execução: `chmod +x backend/mvnw` |
| Frontend não carrega dados | Backend não está a correr |
| Backend sobe mas o `health` mostra `DOWN` | Backend a correr sem ligação à base de dados |
| Login recusado ou `401` | Credenciais erradas, ou o utilizador ainda não existe: definir `ADMIN_USERNAME` e `ADMIN_PASSWORD` no `.env` antes de arrancar, ou usar o perfil `demo` |
| Aviso "Não existe nenhum utilizador de Serviços Académicos" no arranque | `ADMIN_USERNAME` e `ADMIN_PASSWORD` por definir no terminal (passo 3) |
| `403` ou "Sem permissão" | O papel do utilizador não pode usar aquele endpoint ou página |
| O teste de Programação responde `503` | Docker parado ou imagem em falta (`docker build -t studymatch-executor executor`) |
| O perfil `demo` não tem dados ou dá erro de base de dados | A base `studymatch_demo` não foi criada, ou o `GRANT` não foi feito (secção 7) |
