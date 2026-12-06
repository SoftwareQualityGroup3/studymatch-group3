import { matchPath } from 'react-router-dom'

// nome de cada página, para o título do separador e para o aviso a quem usa leitor de ecrã (WCAG 2.4.2)
// o /students/new vem antes do /students/:id, senão o "new" era tratado como um id
const PAGE_TITLES = [
  ['/login', 'Entrar'],
  ['/students', 'Estudantes'],
  ['/students/new', 'Novo estudante'],
  ['/students/:id/edit', 'Editar estudante'],
  ['/students/:id/tests/:competency', 'Teste de nível'],
  ['/students/:id', 'Perfil do estudante'],
  ['/my-tests', 'Testes de nível'],
  ['/my-groups', 'Os meus grupos'],
  ['/contexts', 'Contextos'],
  ['/contexts/new', 'Novo contexto'],
  ['/users/new', 'Novo utilizador'],
  ['/health', 'Estado do sistema'],
  ['/grouping-contexts/:contextId/groups', 'Grupos gerados'],
]

export const APP_NAME = 'StudyMatch'

// nome da página de um endereço, ou null se não for nenhuma conhecida
export function pageNameFor(pathname) {
  const found = PAGE_TITLES.find(([pattern]) => matchPath({ path: pattern, end: true }, pathname))
  return found ? found[1] : null
}

// título do documento: "Estudantes · StudyMatch"
export function documentTitleFor(pathname) {
  const name = pageNameFor(pathname)
  return name ? `${name} · ${APP_NAME}` : APP_NAME
}
