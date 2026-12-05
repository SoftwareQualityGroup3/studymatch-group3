import { apiFetch } from './http'
import { ApiError } from './students'

// mensagem para mostrar quando o backend não manda nenhuma útil
function defaultMessage(status) {
  switch (status) {
    case 400:
      return 'Os dados do utilizador não são válidos.'
    case 403:
      return 'Não tem permissão para criar utilizadores.'
    case 404:
      return 'Estudante não encontrado.'
    case 409:
      return 'Já existe um utilizador com este nome.'
    default:
      return `Erro ${status} ao contactar a api.`
  }
}

// post /api/users (só os Serviços Académicos; responde 201 com o utilizador criado)
// data: { username, password, role, studentId } com studentId só para o papel ESTUDANTE
export async function createUser(data) {
  let response

  try {
    response = await apiFetch('/api/users', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data),
    })
  } catch {
    throw new ApiError(0, 'Não foi possível contactar o servidor.')
  }

  // o corpo pode não ser json (ex: página de erro do proxy)
  let body = null
  try {
    body = await response.json()
  } catch {
    body = null
  }

  if (!response.ok) {
    const fieldErrors = body?.fieldErrors ?? {}
    // nos erros de validação (400) o backend explica o que está mal; nos outros usa-se o texto padrão
    const message =
      response.status === 400
        ? (fieldErrors.general ?? Object.values(fieldErrors)[0] ?? defaultMessage(400))
        : defaultMessage(response.status)
    throw new ApiError(response.status, message, fieldErrors)
  }

  return body
}
