import { authHeader, clearSession } from '../auth/session'

// evento que avisa a aplicação de que o servidor recusou as credenciais (401)
export const UNAUTHORIZED_EVENT = 'studymatch:unauthorized'

// igual ao fetch, mas junta o cabeçalho Authorization quando há sessão
// sem sessão chama o fetch exatamente como o recebeu
export async function apiFetch(url, options) {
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
