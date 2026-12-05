import { authHeader, clearSession } from '../auth/session'

// evento que avisa a aplicação de que o servidor recusou as credenciais (401)
export const UNAUTHORIZED_EVENT = 'studymatch:unauthorized'

// só se fala com a nossa própria api: um caminho que começa por /api/ e sem ".."
// assim o cabeçalho de login nunca pode seguir para outro servidor nem para fora de /api
const API_PREFIX = '/api/'

function isApiUrl(url) {
  return typeof url === 'string' && url.startsWith(API_PREFIX) && !url.includes('..')
}

// igual ao fetch, mas junta o cabeçalho Authorization quando há sessão
// sem sessão chama o fetch exatamente como o recebeu
export async function apiFetch(url, options) {
  if (!isApiUrl(url)) {
    throw new Error('Endereço da api inválido.')
  }

  const header = authHeader()
  const finalOptions = header
    ? { ...options, headers: { ...options?.headers, Authorization: header } }
    : options

  const response = await fetch(url, finalOptions)

  // 401 com sessão = as credenciais deixaram de servir: apaga a sessão e avisa a aplicação,
  // que volta ao ecrã de login
  if (response.status === 401 && header) {
    clearSession()
    window.dispatchEvent(new Event(UNAUTHORIZED_EVENT))
  }

  return response
}
