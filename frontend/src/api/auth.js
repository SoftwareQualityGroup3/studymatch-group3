// erro do login, com o estado http para a página escolher a mensagem
export class LoginError extends Error {
  constructor(status, message) {
    super(message)
    this.name = 'LoginError'
    this.status = status
  }
}

// confirma as credenciais pedindo o utilizador atual (get /api/me)
// devolve { id, username, role, studentId }
// usa o fetch normal porque ainda não há sessão guardada
export async function fetchCurrentUser(token) {
  let response

  try {
    response = await fetch('/api/me', { headers: { Authorization: `Basic ${token}` } })
  } catch {
    throw new LoginError(0, 'Não foi possível contactar o servidor.')
  }

  if (response.status === 401) {
    throw new LoginError(401, 'Utilizador ou palavra-passe incorretos.')
  }

  if (!response.ok) {
    throw new LoginError(response.status, `Erro ${response.status} ao iniciar sessão.`)
  }

  return response.json()
}
