import { useEffect, useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { listContexts } from '../api/contexts'

// só o docente chega aqui (a rota está protegida) e o backend devolve-lhe só os seus contextos
function ContextListPage() {
  const [contexts, setContexts] = useState([])
  // fica true até o backend responder
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  // a página de criar manda o nome do contexto criado para aqui confirmar
  const created = useLocation().state?.created

  useEffect(() => {
    async function loadContexts() {
      try {
        setContexts(await listContexts())
      } catch (e) {
        setError(e.message || 'Não foi possível carregar os contextos.')
      } finally {
        setLoading(false)
      }
    }

    // o void diz que a promessa é ignorada de propósito: os erros já são tratados dentro da função
    void loadContexts()
  }, [])

  return (
    <section>
      <h2>Contextos</h2>

      <div className="actions">
        <Link className="button" to="/contexts/new">Novo contexto</Link>
      </div>

      {created && <p role="status" className="alert alert--success">Contexto "{created}" criado.</p>}

      {loading && <p role="status" className="muted">A carregar...</p>}

      {error && <p role="alert" className="alert alert--danger">{error}</p>}

      {!loading && !error && contexts.length === 0 && <p className="alert">Ainda não tem nenhum contexto.</p>}

      {!loading && !error && contexts.length > 0 && (
        <table>
          <thead>
            <tr>
              <th>Nome</th>
              <th>Unidade curricular</th>
              <th>Estudantes</th>
              <th>Grupos</th>
            </tr>
          </thead>
          <tbody>
            {contexts.map((context) => (
              <tr key={context.id}>
                <td>{context.name}</td>
                {/* a unidade curricular é opcional */}
                <td>{context.courseUnitCode ?? '—'}</td>
                <td>{context.studentIds.length}</td>
                {/* abre a geração e o histórico de grupos deste contexto */}
                <td>
                  <Link to={`/grouping-contexts/${context.id}/groups`}>Gerar grupos</Link>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  )
}

export default ContextListPage
