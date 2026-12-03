import { apiFetch } from './http'
import { ApiError } from './students'

// mensagem para mostrar quando o pedido falha
function defaultMessage(status) {
  switch (status) {
    case 403:
      return 'Só os estudantes podem ver os seus grupos.'
    default:
      return `Erro ${status} ao contactar a api.`
  }
}

// get /api/me/groups: os grupos do estudante autenticado, na geração mais recente de cada contexto
// o estudante vem sempre das credenciais, por isso não se manda nenhum id
// cada grupo: { contextId, contextName, generationId, generatedAt, groupNumber, memberNames, coveredCompetencies }
export async function listMyGroups() {
  let response

  try {
    response = await apiFetch('/api/me/groups')
  } catch {
    throw new ApiError(0, 'Não foi possível contactar o servidor.')
  }

  if (!response.ok) {
    throw new ApiError(response.status, defaultMessage(response.status))
  }

  return response.json()
}
