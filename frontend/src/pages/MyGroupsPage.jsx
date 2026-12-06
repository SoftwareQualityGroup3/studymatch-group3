import { useEffect, useState } from 'react'
import { listMyGroups } from '../api/groups'

// nome de cada competência que se mostra ao estudante
const COMPETENCY_LABELS = {
  PROGRAMMING: 'Programação',
  MATHEMATICS: 'Matemática',
  DATABASES: 'Bases de dados',
  SOFTWARE_ENGINEERING: 'Engenharia de software',
}

// data e hora no formato português; se vier inválida, mostra o texto como veio
function formatDate(value) {
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? String(value) : date.toLocaleString('pt-PT')
}

// "Os meus grupos": só o estudante vê, e só os seus
// o backend não manda scores nem níveis dos colegas, apenas os nomes e as competências do grupo
function MyGroupsPage() {
  // grupos que vêm do backend
  const [groups, setGroups] = useState([])
  // fica true até o backend responder
  const [loading, setLoading] = useState(true)
  // mensagem de erro se o pedido falhar
  const [error, setError] = useState('')

  // corre uma vez quando a página abre
  useEffect(() => {
    async function loadGroups() {
      try {
        setGroups(await listMyGroups())
      } catch {
        setError('Não foi possível carregar os seus grupos.')
      } finally {
        setLoading(false)
      }
    }

    // o void diz que a promessa é ignorada de propósito: os erros já são tratados dentro da função
    void loadGroups()
  }, [])

  return (
    <section>
      <h2>Os meus grupos</h2>

      {loading && <p role="status" className="muted">A carregar...</p>}

      {error && <p role="alert" className="alert alert--danger">{error}</p>}

      {/* correu bem mas o docente ainda não gerou grupos para si */}
      {!loading && !error && groups.length === 0 && (
        <p className="alert">Ainda não tem nenhum grupo atribuído.</p>
      )}

      {/* um cartão por grupo */}
      <div className="card-grid">
        {!loading &&
          !error &&
          groups.map((group) => (
            <article className="card" key={`${group.generationId}-${group.groupNumber}`}>
            <h3>
              {group.contextName}: grupo {group.groupNumber}
            </h3>
            <p>Gerado em {formatDate(group.generatedAt)}</p>

            <h4>Colegas</h4>
            <ul>
              {group.memberNames.map((name) => (
                <li key={name}>{name}</li>
              ))}
            </ul>

            <h4>Competências do grupo</h4>
            {group.coveredCompetencies.length === 0 ? (
              <p>Sem competências fortes identificadas.</p>
            ) : (
              <ul>
                {group.coveredCompetencies.map((competency) => (
                  <li key={competency}>{COMPETENCY_LABELS[competency] ?? competency}</li>
                ))}
              </ul>
            )}
          </article>
        ))}
      </div>
    </section>
  )
}

export default MyGroupsPage
