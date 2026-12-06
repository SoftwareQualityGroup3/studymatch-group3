import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { listTests } from '../api/levelTests'
import { COMPETENCIES, formatScore } from '../levelTests/constants'

// texto para cada estado do teste
// um teste que ainda não tem sessão no backend está "por fazer"
const STATUS_LABELS = {
  PENDING: 'Por fazer',
  IN_PROGRESS: 'Em curso',
  FINISHED: 'Terminado',
}

const ACTION_LABELS = {
  PENDING: 'Começar teste',
  IN_PROGRESS: 'Continuar teste',
}

function errorMessage(error) {
  if (error.status === 403) return 'Só o próprio estudante vê os seus testes de nível.'
  return 'Não foi possível carregar os testes de nível. Verifique se o backend está ligado.'
}

// secção "Testes de nível" do detalhe do estudante (S3-04)
// um cartão por competência com o estado e, se terminou, o resultado
function LevelTestsSection({ studentId }) {
  // guarda também o estudante a que o resultado pertence
  // assim nunca se mostram os testes de outro estudante
  const [result, setResult] = useState({ studentId: null, tests: null, error: '' })

  useEffect(() => {
    // fica true se o estudante mudar antes da resposta chegar
    let ignore = false

    async function loadTests() {
      try {
        const tests = await listTests(studentId)
        if (!ignore) setResult({ studentId, tests, error: '' })
      } catch (e) {
        if (!ignore) setResult({ studentId, tests: null, error: errorMessage(e) })
      }
    }

    void loadTests()

    return () => {
      ignore = true
    }
  }, [studentId])

  const loading = result.studentId !== studentId
  const byCompetency = Object.fromEntries((result.tests ?? []).map((test) => [test.competency, test]))

  return (
    <section data-testid="level-tests">
      <h3>Testes de nível</h3>

      {loading && <p role="status" className="muted">A carregar...</p>}

      {!loading && result.error && <p role="alert" className="alert alert--danger">{result.error}</p>}

      {!loading && result.tests && (
        <>
          {result.tests.length === 0 && <p className="alert">Ainda não fez nenhum teste de nível.</p>}

          <ul className="card-grid">
            {COMPETENCIES.map(({ key, label }) => {
              const test = byCompetency[key]
              const status = test?.status ?? 'PENDING'

              return (
                <li key={key}>
                  <article className="card" data-status={status} aria-label={`Teste de ${label}`}>
                    <h4>{label}</h4>
                    <p>Estado: {STATUS_LABELS[status] ?? status}</p>

                    {status === 'FINISHED' && <p>Resultado: {formatScore(test.score)}</p>}

                    {ACTION_LABELS[status] && (
                      <Link
                        className="button"
                        to={`/students/${studentId}/tests/${key}`}
                        aria-label={`${ACTION_LABELS[status]} de ${label}`}
                      >
                        {ACTION_LABELS[status]}
                      </Link>
                    )}
                  </article>
                </li>
              )
            })}
          </ul>
        </>
      )}
    </section>
  )
}

export default LevelTestsSection
