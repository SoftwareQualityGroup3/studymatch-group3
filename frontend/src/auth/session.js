// guarda a sessão (credenciais e dados do utilizador) só no sessionStorage:
// desaparece quando o separador fecha e nunca vai para o localStorage
const KEY = 'studymatch.session'

// codifica "utilizador:palavra-passe" em base64, que é o formato do HTTP Basic
// o btoa só aceita caracteres simples, por isso o texto passa primeiro a bytes (utf-8)
// assim as palavras-passe com acentos também funcionam
export function encodeBasic(username, password) {
  const bytes = new TextEncoder().encode(`${username}:${password}`)
  let binary = ''
  bytes.forEach((byte) => {
    binary += String.fromCharCode(byte)
  })
  return btoa(binary)
}

// grava { token, user }; o token é o texto que vai depois de "Basic " no cabeçalho
export function saveSession(session) {
  try {
    sessionStorage.setItem(KEY, JSON.stringify(session))
  } catch {
    // o storage pode estar bloqueado (janela privada); sem ele a sessão não sobrevive ao refresh
  }
}

// devolve a sessão guardada ou null se não houver (ou se estiver estragada)
export function loadSession() {
  try {
    const session = JSON.parse(sessionStorage.getItem(KEY))
    return session?.token && session?.user?.role ? session : null
  } catch {
    return null
  }
}

// termina a sessão
export function clearSession() {
  try {
    sessionStorage.removeItem(KEY)
  } catch {
    // sem storage não há nada para apagar
  }
}

// valor do cabeçalho Authorization, ou null se não houver sessão
export function authHeader() {
  const session = loadSession()
  return session ? `Basic ${session.token}` : null
}
