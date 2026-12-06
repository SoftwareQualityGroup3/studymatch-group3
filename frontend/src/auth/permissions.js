import { ROLES } from './roles'
import { loadSession } from './session'

// o utilizador autenticado, lido da sessão guardada (ou null)
// lê diretamente do sessionStorage para as páginas não dependerem do AuthProvider
export function currentUser() {
  return loadSession()?.user ?? null
}

// quem pode editar estudantes e registar notas (igual às regras do backend, ADR-006)
export function canManageStudents(user) {
  return user?.role === ROLES.ACADEMIC_SERVICES
}

// quem pode ver a lista de estudantes
export function canListStudents(user) {
  return user?.role === ROLES.TEACHER || user?.role === ROLES.ACADEMIC_SERVICES
}

// só o próprio estudante faz os seus testes de nível (o backend dá 403 a todos os outros)
export function canTakeTests(user, studentId) {
  return user?.role === ROLES.STUDENT && Number(user.studentId) === Number(studentId)
}
