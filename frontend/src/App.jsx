import { Navigate, NavLink, Route, Routes } from 'react-router-dom'
import { AuthProvider, useAuth } from './auth/AuthContext'
import RequireRole from './auth/RequireRole'
import { menuFor, ROLE_LABELS, ROLES } from './auth/roles'
import LevelTestsSection from './components/LevelTestsSection'
import RouteAnnouncer, { MAIN_ID } from './components/RouteAnnouncer'
import ContextCreatePage from './pages/ContextCreatePage'
import ContextListPage from './pages/ContextListPage'
import CreateUserPage from './pages/CreateUserPage'
import GroupGenerationPage from './pages/GroupGenerationPage'
import HealthPage from './pages/HealthPage'
import LevelTestPage from './pages/LevelTestPage'
import LoginPage from './pages/LoginPage'
import MyGroupsPage from './pages/MyGroupsPage'
import StudentCreatePage from './pages/StudentCreatePage'
import StudentDetailPage from './pages/StudentDetailPage'
import StudentEditPage from './pages/StudentEditPage'
import StudentListPage from './pages/StudentListPage'

// quem lista estudantes e quem os gere
const LIST_ROLES = [ROLES.TEACHER, ROLES.ACADEMIC_SERVICES]
const MANAGE_ROLES = [ROLES.ACADEMIC_SERVICES]
const STUDENT_ROLES = [ROLES.STUDENT]
const TEACHER_ROLES = [ROLES.TEACHER]
// quem vê as gerações de grupos de um contexto (ADR-006): o docente dono e os Serviços Académicos
// só o docente gera; o backend recusa a geração aos Serviços Académicos com 403
const GENERATION_ROLES = [ROLES.TEACHER, ROLES.ACADEMIC_SERVICES]

// aviso para um utilizador estudante que ainda não está ligado a nenhum estudante
function NoStudentLinked() {
  return (
    <p role="alert">
      A sua conta não está ligada a nenhum estudante. Fale com os Serviços Académicos.
    </p>
  )
}

// a raiz leva cada papel à sua página inicial
function HomeRedirect() {
  const { user } = useAuth()

  if (user.role === ROLES.STUDENT) {
    // um utilizador estudante tem de estar ligado a um estudante
    if (!user.studentId) {
      return <NoStudentLinked />
    }
    return <Navigate to={`/students/${user.studentId}`} replace />
  }

  return <Navigate to="/students" replace />
}

// entrada "Testes de nível" do menu do estudante
// não é um ecrã novo: mostra a secção dos testes de nível da #113 para o estudante da sessão
function MyLevelTests() {
  const { user } = useAuth()

  if (!user.studentId) {
    return <NoStudentLinked />
  }
  return <LevelTestsSection studentId={user.studentId} />
}

// o cabeçalho com o menu do papel e o botão para sair
// o cabeçalho: logótipo, menu do papel (com a página atual marcada) e o utilizador
function Header() {
  const { user, signOut } = useAuth()

  return (
    <header className="app-header">
      <div className="container app-header__inner">
        <h1 className="app-logo">
          <span className="app-logo__mark" aria-hidden="true">SM</span>
          StudyMatch
        </h1>

        <nav className="app-nav" aria-label="Menu principal">
          {menuFor(user).map((item) => (
            <NavLink key={item.to} to={item.to}>
              {item.label}
            </NavLink>
          ))}
          <NavLink to="/health">Estado do sistema</NavLink>
          {!user && <NavLink to="/login">Entrar</NavLink>}
        </nav>

        {user && (
          <div className="app-user">
            <span>
              {user.username} ({ROLE_LABELS[user.role] ?? user.role})
            </span>
            <button type="button" className="button--secondary" onClick={signOut}>
              Terminar sessão
            </button>
          </div>
        )}
      </div>
    </header>
  )
}

// aqui liga-se cada endereço a uma página
// cada rota diz que papéis a podem ver; sem a lista basta estar autenticado
function AppContent() {
  return (
    <div className="app">
      {/* primeiro elemento da página: quem usa o teclado salta o menu e vai direto ao conteúdo (WCAG 2.4.1) */}
      <a
        className="skip-link"
        href={`#${MAIN_ID}`}
        onClick={(event) => {
          event.preventDefault()
          document.getElementById(MAIN_ID)?.focus()
        }}
      >
        Saltar para o conteúdo
      </a>

      <Header />
      <RouteAnnouncer />

      <main id={MAIN_ID} tabIndex={-1} className="container app-main">
        <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/" element={<RequireRole><HomeRedirect /></RequireRole>} />
        <Route path="/students" element={<RequireRole roles={LIST_ROLES}><StudentListPage /></RequireRole>} />
        {/* o /new tem de vir antes do /:id, senão o "new" era tratado como um id */}
        <Route path="/students/new" element={<RequireRole roles={MANAGE_ROLES}><StudentCreatePage /></RequireRole>} />
        {/* o :id é a parte que muda, tipo /students/4; o backend decide quem pode ver cada estudante */}
        <Route path="/students/:id" element={<RequireRole><StudentDetailPage /></RequireRole>} />
        <Route path="/students/:id/edit" element={<RequireRole roles={MANAGE_ROLES}><StudentEditPage /></RequireRole>} />
        {/* só o estudante faz os seus testes de nível; o backend confirma que são os dele */}
        <Route path="/students/:id/tests/:competency" element={<RequireRole roles={STUDENT_ROLES}><LevelTestPage /></RequireRole>} />
        {/* só o estudante vê a lista dos seus testes de nível */}
        <Route path="/my-tests" element={<RequireRole roles={STUDENT_ROLES}><MyLevelTests /></RequireRole>} />
        {/* só o estudante vê os seus grupos */}
        <Route path="/my-groups" element={<RequireRole roles={STUDENT_ROLES}><MyGroupsPage /></RequireRole>} />
        {/* só o docente tem contextos; o backend só lhe mostra os seus */}
        <Route path="/contexts" element={<RequireRole roles={TEACHER_ROLES}><ContextListPage /></RequireRole>} />
        <Route path="/contexts/new" element={<RequireRole roles={TEACHER_ROLES}><ContextCreatePage /></RequireRole>} />
        {/* só os Serviços Académicos criam utilizadores */}
        <Route path="/users/new" element={<RequireRole roles={MANAGE_ROLES}><CreateUserPage /></RequireRole>} />
        {/* o estado do sistema é público, como no backend */}
        <Route path="/health" element={<HealthPage />} />
        {/* geração e histórico de grupos de um contexto; o backend confirma se o docente é o dono */}
        <Route path="/grouping-contexts/:contextId/groups" element={<RequireRole roles={GENERATION_ROLES}><GroupGenerationPage /></RequireRole>} />
        </Routes>
      </main>

      <footer className="app-footer">
        <div className="container">
          <p>StudyMatch · Grupo 3 · Qualidade de Software</p>
        </div>
      </footer>
    </div>
  )
}

// o AuthProvider está dentro do App para o menu e as rotas saberem quem está autenticado
function App() {
  return (
    <AuthProvider>
      <AppContent />
    </AuthProvider>
  )
}

export default App
