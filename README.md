# StudyMatch

Plataforma inteligente de apoio à gestão da identidade académica, trajetória, perfil de competências e formação otimizada de grupos de estudantes.

---

## 1. Contexto e Objetivo do Produto

O **StudyMatch** é uma aplicação desenvolvida no âmbito académico com o objetivo de acompanhar o percurso dos estudantes, consolidar as suas competências (através de evidências curriculares e não curriculares) e auxiliar docentes na criação de contextos de agrupamento dinâmicos e equilibrados.

Principais áreas funcionais:
- **Identidade Académica e Contexto de Curso** (`docs/use-cases/identidade-estudante.md`)
- **Trajetória Académica** (`docs/use-cases/trajetoria-academica.md`)
- **Perfil do Estudante e Competências** (`docs/use-cases/perfil-estudante.md`, `docs/use-cases/competencias.md`)
- **Estratégia de Cold Start** (`docs/use-cases/cold-start.md`)
- **Contexto de Agrupamento** (`docs/use-cases/contexto-agrupamento.md`)

### Âmbito do Sprint 3 (Papéis, Testes de Nível e Formação de Grupos)

O Sprint 3 acrescenta, sobre a fatia vertical do Sprint 2 (**Frontend → API → Lógica de negócio → Persistência**), o seguinte:

- **Autenticação e papéis:** a API exige autenticação (HTTP Basic, palavras-passe com BCrypt) em tudo menos em `GET /api/health`. Há três papéis, **Estudante**, **Docente** e **Serviços Académicos**, com regras de acesso por endpoint (ADR-006). O primeiro utilizador de Serviços Académicos nasce das variáveis `ADMIN_USERNAME` e `ADMIN_PASSWORD`, e é ele que cria os restantes. O frontend tem login, logout e menus por papel.
- **Testes de nível (cold start):** o estudante faz testes de Matemática, Bases de Dados, Engenharia de Software e Programação. O perfil passa a combinar as notas e o resultado do teste, com um valor de confiança (ADR-004). A autoavaliação de 1 a 5 saiu do ecrã do estudante. O teste de Programação corre o código num contentor Docker.
- **Contextos de agrupamento:** o docente cria contextos e escolhe os estudantes que participam.
- **Formação de grupos:** a geração de grupos de 4 ou 5 estudantes usa a estratégia "Troca Justa e Resiliência" (ADR-005) e guarda cada geração, com a explicação de cada grupo (score, mapa de ajuda, resiliência e razões). O estudante vê os seus grupos.
- **Qualidade, segurança e desempenho:** dataset de demonstração (perfil `demo`), testes manuais de segurança, análise do ZAP, teste de carga com JMeter e métricas de qualidade (JaCoCo, PIT e SonarQube). Ver a secção 8.

As decisões do Sprint 3 estão em [`docs/decisoes-sprint3.md`](docs/decisoes-sprint3.md); as do Sprint 2 (modelo, fórmula do perfil, cold start) em [`docs/decisoes-sprint2.md`](docs/decisoes-sprint2.md).

---

## 2. Equipa

- **Ricardo Silva**
- **Guilherme Ribeiro**
- **João Xavier**
- **Alexandre Veiga**

---

## 3. Stack Tecnológica

- **Backend:** Java 21, Spring Boot 4.1.1 (Web, Data JPA, Validation, Security), Flyway, MySQL 8.4 LTS, build com Maven Wrapper
- **Frontend:** React, React Router, Vite, Vitest (`frontend/`)
- **Executor de código:** imagem Docker `studymatch-executor` (`executor/`), só para o teste de Programação
- **Base de Dados:** MySQL local, com duas bases: `studymatch` (desenvolvimento) e `studymatch_test` (testes)
- **Testes:** JUnit 5, Mockito e MockMvc no backend; Vitest e React Testing Library no frontend

---

## 4. Pré-requisitos

| Ferramenta | Versão |
| --- | --- |
| Java (JDK) | 21 |
| Node.js | 20 ou superior (LTS recomendada), com `npm` |
| MySQL Community Server | 8.4 LTS, a correr em `localhost:3306` |
| Docker (Docker Desktop ou Docker Engine) | Só para o teste de Programação (opcional) |

O Maven **não** precisa de ser instalado: o projeto inclui o Maven Wrapper (`backend/mvnw` e `backend/mvnw.cmd`), que descarrega a versão certa na primeira execução (é preciso ligação à internet).
O **Docker** só é necessário para o teste de Programação, que corre o código dos estudantes num contentor isolado. Sem ele a aplicação funciona e os outros testes não são afetados; o teste de Programação responde 503. Para o ativar, com o Docker a correr, constrói a imagem uma vez, na raiz do projeto:

```bash
docker build -t studymatch-executor executor
```

O `clean verify` do backend não precisa do Docker. Se o backend arrancar a partir de um IDE e não encontrar o comando `docker`, indica o caminho completo em `studymatch.executor.docker-command` (por omissão é `docker`). A segurança do executor está descrita em [`docs/security/code-runner.md`](docs/security/code-runner.md).

---

## 5. Instruções de Setup e Execução (Clone Limpo)

```bash
git clone https://github.com/SoftwareQualityGroup3/studymatch-group3.git
cd studymatch-group3
```

### Passo 1: Criar as bases de dados e o utilizador (MySQL)

Abrir o MySQL Command Line Client (ou outro cliente SQL) como `root` e executar, trocando `<password>` por uma password à escolha:

```sql
CREATE DATABASE IF NOT EXISTS studymatch CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS studymatch_test CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER IF NOT EXISTS 'studymatch'@'localhost' IDENTIFIED BY '<password>';
GRANT ALL PRIVILEGES ON studymatch.* TO 'studymatch'@'localhost';
GRANT ALL PRIVILEGES ON studymatch_test.* TO 'studymatch'@'localhost';
FLUSH PRIVILEGES;
```

Detalhes e resolução de problemas em [`docs/database-setup.md`](docs/database-setup.md).

> A password nunca é escrita no repositório. Fica apenas no ficheiro `.env` local (passo seguinte), que está no `.gitignore`.

### Passo 2: Configurar as variáveis de ambiente

Na raiz do projeto:

```bash
cp .env.example .env
```

Editar o `.env` e definir:

- `DB_PASSWORD`: a password do passo 1;
- `ADMIN_USERNAME` e `ADMIN_PASSWORD`: o utilizador inicial de Serviços Académicos. É criado no arranque do backend se ainda não existir nenhum utilizador desse papel; sem estas duas variáveis não há ninguém que consiga entrar e criar utilizadores (o backend regista um aviso). Trocar `ADMIN_PASSWORD` por uma password à escolha.

Os restantes valores (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`) já estão certos para a configuração acima.

### Passo 3: Carregar as variáveis no terminal

As variáveis têm de existir no terminal onde se corre o backend e os testes. Na raiz do projeto:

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

> Estas variáveis só valem para o terminal atual. Num terminal novo, repetir este passo.

### Passo 4: Compilar e testar o backend

O `StudyMatchApplicationTest` arranca o Spring e liga-se à base de dados, por isso os testes devem correr contra a base de **testes**. Substituir `DB_NAME` só para este comando:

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

O `clean verify` descarrega as dependências, compila, executa os testes unitários (JUnit 5) e produz o artefacto. Termina com `BUILD SUCCESS` e gera:

```text
backend/target/studymatch-backend-0.0.1-SNAPSHOT.jar
```

### Passo 5: Correr o backend (terminal 1)

Com as variáveis carregadas (passo 3) e a apontar para a base de desenvolvimento (`DB_NAME=studymatch`):

```bash
cd backend
./mvnw spring-boot:run          # Windows: .\mvnw.cmd spring-boot:run
```

No primeiro arranque o Flyway cria as tabelas e carrega as unidades curriculares (migrações `V1` a `V11`). O backend fica em `http://localhost:8080`. Para confirmar:

```bash
curl -i http://localhost:8080/api/health
```

Resposta esperada (`200`): `{ "status": "UP", "database": "UP" }`. O `health` é o único endpoint público; os outros respondem `401` sem credenciais. Para confirmar o utilizador inicial (trocar `<password>` pelo `ADMIN_PASSWORD`):

```bash
curl -u admin:<password> http://localhost:8080/api/me
```

Se mudaste o `ADMIN_USERNAME`, usa o teu valor em vez de `admin`.

Em alternativa, é possível arrancar o artefacto gerado no passo 4, a partir da pasta `backend/`:

```bash
java -jar target/studymatch-backend-0.0.1-SNAPSHOT.jar
```

### Passo 6: Correr o frontend (terminal 2)

```bash
cd frontend
npm ci
npm run dev
```

Abrir <http://localhost:5173>. O Vite reencaminha os pedidos `/api` para `localhost:8080`, por isso o backend tem de estar a correr.

A aplicação abre no ecrã de **Entrar**. Entrar com o utilizador inicial (`ADMIN_USERNAME` e `ADMIN_PASSWORD`, papel Serviços Académicos): o menu mostra "Estudantes" e "Novo utilizador". Os Serviços Académicos criam daí os utilizadores Docente e Estudante; cada papel vê um menu diferente. A sessão fica só no `sessionStorage` do separador e desaparece ao fechá-lo.

### Passo 7: Testar e compilar o frontend

```bash
cd frontend
npm test            # testes (Vitest)
npm run build       # build de produção, gera frontend/dist/
```

### Passo 8 (opcional): Dados de demonstração

O perfil Spring `demo` carrega dados fictícios para a demonstração, o Postman, o JMeter e o ZAP. Usa uma base própria, `studymatch_demo`, por isso nunca mistura estes dados com os da base normal.

**1. Criar a base de demonstração** (no MySQL, como `root`, uma só vez):

```sql
CREATE DATABASE IF NOT EXISTS studymatch_demo CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
GRANT ALL PRIVILEGES ON studymatch_demo.* TO 'studymatch'@'localhost';
FLUSH PRIVILEGES;
```

**2. Arrancar o backend com o perfil `demo`** (com as variáveis carregadas, passo 3):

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

No primeiro arranque os dados são criados; nos seguintes não se repetem. Para recomeçar, apagar e voltar a criar a base `studymatch_demo`. Para usar outro nome de base, definir `DEMO_DB_NAME`.

**O que é carregado**

- **23 estudantes** (`DEMO001` a `DEMO023`, de vários cursos e anos): 8 com notas e testes, 5 só com teste, 6 só com notas e 4 sem nada (perfil `null`). Há perfis complementares: `DEMO001`, `DEMO007` e `DEMO016` são fortes em Bases de Dados e fracos em Matemática; `DEMO002`, `DEMO014` e `DEMO019` são o contrário.
- **Utilizadores**, todos com a palavra-passe `StudyMatchDemo1`:

| Papel | Utilizador |
| --- | --- |
| Serviços Académicos | `demo.sa` |
| Docente 1 | `demo.docente1` |
| Docente 2 | `demo.docente2` |
| Estudante (um por estudante) | `demo001` a `demo023` |

- **Dois contextos de agrupamento:** "Demo - turma completa (Docente 1)", com os 23 estudantes, e "Demo - turma reduzida (Docente 2)", com 8.

Para confirmar, com o backend a correr:

```bash
curl -u demo.docente1:StudyMatchDemo1 http://localhost:8080/api/me
```

No frontend, entrar com um destes utilizadores. Por exemplo, com `demo.docente1` o menu tem "Contextos": abrir o contexto "Demo - turma completa (Docente 1)", ir a "Gerar grupos" e gerar os grupos (23 estudantes dão 5, 5, 5, 4 e 4). Com `demo001` o estudante vê o seu perfil, os testes de nível (o de Programação precisa do Docker, ver a secção 4) e "Os meus grupos". Os cenários completos estão em [`docs/readme-como-executar.md`](docs/readme-como-executar.md).

> A palavra-passe de demonstração é pública: usar este perfil só em desenvolvimento, nunca em produção.

---

## 6. Resumo dos Comandos

| O quê | Pasta | Comando |
| --- | --- | --- |
| Build + testes + artefacto do backend | `backend/` | `DB_NAME=studymatch_test ./mvnw clean verify` |
| Correr o backend | `backend/` | `./mvnw spring-boot:run` |
| Instalar dependências do frontend | `frontend/` | `npm ci` |
| Correr o frontend | `frontend/` | `npm run dev` |
| Imagem do executor (teste de Programação, opcional) | raiz | `docker build -t studymatch-executor executor` |
| Testes do frontend | `frontend/` | `npm test` |
| Build do frontend | `frontend/` | `npm run build` |

No Windows, usar `.\mvnw.cmd` em vez de `./mvnw`.

---

## 7. Problemas Comuns

| Sintoma | Causa provável |
| --- | --- |
| `Could not resolve placeholder 'DB_USER'` | Variáveis não carregadas neste terminal (passo 3) |
| `Can't connect to MySQL server` | Serviço MySQL parado |
| `Access denied for user` | Utilizador ou password incorretos no `.env` |
| `Unknown database 'studymatch_test'` | Base de testes ainda não criada (passo 1) |
| `StudyMatchApplicationTest` falha com erro de ligação | MySQL parado ou variáveis em falta; este é o único teste que precisa de base de dados |
| `Permission denied` ao correr `./mvnw` | Falta a permissão de execução: `chmod +x backend/mvnw` |
| Frontend mostra erros ao carregar dados | Backend não está a correr |
| Login recusado ("Utilizador ou palavra-passe incorretos") | Credenciais erradas, ou ainda não existe o utilizador (definir `ADMIN_USERNAME` e `ADMIN_PASSWORD` no `.env` antes de arrancar o backend, ou usar o perfil `demo`) |
| Aviso "Não existe nenhum utilizador de Serviços Académicos" no arranque | `ADMIN_USERNAME` e `ADMIN_PASSWORD` por definir no terminal (passo 3) |
| "Sem permissão" (`403`) | O papel do utilizador não pode usar aquela página (ver o ADR-006) |
| O teste de Programação responde 503 | Docker parado ou imagem em falta (`docker build -t studymatch-executor executor`) |

Mais detalhe em [`docs/readme-como-executar.md`](docs/readme-como-executar.md).

---

## 8. Documentação

- [`docs/readme-como-executar.md`](docs/readme-como-executar.md) — guia de execução detalhado
- [`docs/database-setup.md`](docs/database-setup.md) — base de dados e variáveis de ambiente
- [`docs/decisoes-sprint2.md`](docs/decisoes-sprint2.md) e [`docs/decisoes-sprint3.md`](docs/decisoes-sprint3.md) — decisões de design dos Sprints 2 e 3
- [`docs/decisions/`](docs/decisions/) — ADR-004 (cold start), ADR-005 (matching "Troca Justa e Resiliência") e ADR-006 (papéis e autenticação); estratégia em [`docs/matching-strategy.md`](docs/matching-strategy.md)
- [`docs/security/`](docs/security/) — testes manuais de segurança, relatório do ZAP e segurança do executor de código
- [`docs/performance/jmeter-report.md`](docs/performance/jmeter-report.md) e [`performance/README.md`](performance/README.md) — teste de carga com JMeter
- [`docs/quality/`](docs/quality/) e [`docs/testing/`](docs/testing/) — métricas de qualidade, melhorias, estratégia de testes e registo de regressão
- [`postman/`](postman/) — coleção Postman e ambiente local
- [`docs/architecture.md`](docs/architecture.md) e [`docs/tech-stack.md`](docs/tech-stack.md) — arquitetura e stack
- [`CONTRIBUTING.md`](CONTRIBUTING.md) e [`DevelopmentWorkflow.md`](DevelopmentWorkflow.md) — processo de trabalho (Issue → Branch → PR → Review → Merge)
