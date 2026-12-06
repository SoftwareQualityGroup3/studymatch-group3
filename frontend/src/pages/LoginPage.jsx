import { useState } from 'react'
import { Navigate, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

function LoginPage() {
  const { user, signIn } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()

  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  // true enquanto o servidor confirma as credenciais, para não se carregar duas vezes
  const [submitting, setSubmitting] = useState(false)

  // para onde ir depois de entrar: a página que o utilizador queria ou a raiz
  const destination = location.state?.from?.pathname ?? '/'

  // quem já tem sessão não precisa de ver o login
  if (user) {
    return <Navigate to={destination} replace />
  }

  async function handleSubmit(event) {
    // evita que o browser recarregue a página
    event.preventDefault()
    setError('')
    setSubmitting(true)

    try {
      await signIn(username, password)
      navigate(destination, { replace: true })
    } catch (e) {
      setError(e.message)
      setSubmitting(false)
    }
  }

  return (
    <section>
      <h2>Entrar</h2>

      <form className="form" onSubmit={handleSubmit}>
        <div className="form-field">
          <label htmlFor="username">Utilizador</label>
          <input
            id="username"
            value={username}
            onChange={(event) => setUsername(event.target.value)}
            autoComplete="username"
            required
          />
        </div>

        <div className="form-field">
          <label htmlFor="password">Palavra-passe</label>
          <input
            id="password"
            type="password"
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            autoComplete="current-password"
            required
          />
        </div>

        {/* só aparece se o login falhou */}
        {error && (
          <p role="alert" className="alert alert--danger">
            {error}
          </p>
        )}

        <button type="submit" disabled={submitting}>
          {submitting ? 'A entrar...' : 'Entrar'}
        </button>
      </form>
    </section>
  )
}

export default LoginPage
