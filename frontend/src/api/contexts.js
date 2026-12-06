import { apiFetch } from './http'
import { ApiError } from './students'

const CONTEXTS_URL = '/api/grouping-contexts'

// mensagem para mostrar quando o backend não manda nenhuma útil
function defaultMessage(status) {
  switch (status) {
    case 400:
      return 'Os dados do contexto não são válidos.'
    case 403:
      return 'Só os docentes podem criar contextos.'
    case 404:
      return 'Estudante ou unidade curricular não encontrado.'
    case 409:
      return 'Já existe um contexto com este nome.'
    default:
      return `Erro ${status} ao contactar a api.`
  }
}

// faz o pedido e converte qualquer falha num erro da api
async function request(url, options) {
  let response

  try {
    response = await apiFetch(url, options)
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

// get /api/grouping-contexts (o docente recebe só os seus contextos)
// cada contexto: { id, name, courseUnitCode, createdAt, studentIds }
export function listContexts() {
  return request(CONTEXTS_URL)
}

// post /api/grouping-contexts (só o docente; responde 201 com o contexto criado)
// o backend exige pelo menos um estudante; a unidade curricular é opcional e fica de fora
export function createContext({ name, studentIds }) {
  return request(CONTEXTS_URL, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ name, studentIds }),
  })
}
