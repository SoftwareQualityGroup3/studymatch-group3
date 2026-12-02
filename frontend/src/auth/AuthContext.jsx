import { createContext, useContext, useEffect, useState } from 'react'
import { fetchCurrentUser } from '../api/auth'
import { UNAUTHORIZED_EVENT } from '../api/http'
import { clearSession, encodeBasic, loadSession, saveSession } from './session'

// guarda quem está autenticado e põe isso à disposição de toda a aplicação
const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  // começa com a sessão que já estiver no sessionStorage (sobrevive a um refresh)
  const [session, setSession] = useState(() => loadSession())

  // quando o servidor recusa as credenciais, a sessão fica a null
  // e as rotas protegidas mandam o utilizador para o login
  useEffect(() => {
    const onUnauthorized = () => setSession(null)
    window.addEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
    return () => window.removeEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
  }, [])

  // confirma as credenciais no servidor e só guarda a sessão se estiverem certas
  async function signIn(username, password) {
    const token = encodeBasic(username, password)
    const user = await fetchCurrentUser(token)
    const next = { token, user }
    saveSession(next)
    setSession(next)
  }

  function signOut() {
    clearSession()
    setSession(null)
  }

  return (
    <AuthContext.Provider value={{ user: session?.user ?? null, signIn, signOut }}>
      {children}
    </AuthContext.Provider>
  )
}

// usado pelas páginas: const { user, signIn, signOut } = useAuth()
export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth só pode ser usado dentro do AuthProvider')
  }
  return context
}
