import { Navigate, useLocation } from 'react-router-dom'
import ForbiddenPage from '../pages/ForbiddenPage'
import { useAuth } from './AuthContext'

// protege uma rota:
// sem sessão manda para o login (e lembra para onde o utilizador queria ir);
// com sessão mas sem o papel certo mostra "sem permissão".
// sem a lista de papéis basta estar autenticado
function RequireRole({ roles, children }) {
  const { user } = useAuth()
  const location = useLocation()

  if (!user) {
    return <Navigate to="/login" replace state={{ from: location }} />
  }

  if (roles && !roles.includes(user.role)) {
    return <ForbiddenPage />
  }

  return children
}

export default RequireRole
