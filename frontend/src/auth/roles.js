// os três papéis do backend (enum Role) e o nome que se mostra ao utilizador
export const ROLES = {
  STUDENT: 'ESTUDANTE',
  TEACHER: 'DOCENTE',
  ACADEMIC_SERVICES: 'SERVICOS_ACADEMICOS',
}

export const ROLE_LABELS = {
  ESTUDANTE: 'Estudante',
  DOCENTE: 'Docente',
  SERVICOS_ACADEMICOS: 'Serviços Académicos',
}

// ligações do menu de cada papel
// a geração de grupos abre-se a partir de cada contexto (ligação na lista de contextos)
export function menuFor(user) {
  switch (user?.role) {
    case ROLES.STUDENT: {
      // "Os meus grupos" não precisa de estudante associado: sem ele o backend devolve uma lista vazia
      const items = [{ to: '/my-groups', label: 'Os meus grupos' }]
      // o perfil e os testes de nível só aparecem se a conta estiver ligada a um estudante (e são sempre os dele)
      return user.studentId
        ? [
            { to: `/students/${user.studentId}`, label: 'O meu perfil' },
            { to: '/my-tests', label: 'Testes de nível' },
            ...items,
          ]
        : items
    }
    case ROLES.TEACHER:
      return [
        { to: '/students', label: 'Estudantes' },
        { to: '/contexts', label: 'Contextos' },
      ]
    case ROLES.ACADEMIC_SERVICES:
      return [
        { to: '/students', label: 'Estudantes' },
        { to: '/users/new', label: 'Novo utilizador' },
      ]
    default:
      return []
  }
}
