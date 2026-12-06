import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getStudentProfile } from '../api/students'
import { COMPETENCIES } from '../levelTests/constants'
import RadarChart from './RadarChart'

// texto para cada origem que o backend pode mandar (enum ProfileSource)
const SOURCE_LABELS = {
  ACADEMIC: 'Notas',
  TEST: 'Teste',
  MIXED: 'Notas e teste',
}

// nome do evento que avisa que o perfil mudou
// quem registar um resultado académico (S2-06) dispara-o
const REFRESH_EVENT = 'student-profile-refresh'

// pontuação em texto
// null quer dizer que não há dados, por isso nunca se mostra como 0
function formatScore(score) {
  if (score === null || score === undefined) return 'Sem dados'
  return `${score.toFixed(2)} / 20`
}

// origem em texto
// sem pontuação não há origem para mostrar
function formatSource(result) {
  if (!result || result.score === null || result.score === undefined) return '—'
  return SOURCE_LABELS[result.source] ?? result.source
}

// confiança (0 a 1) em percentagem, ex: 0.5 -> "50 %"
// sem pontuação não há confiança para mostrar
function formatConfidence(result) {
  if (!result || result.score === null || result.score === undefined) return '—'
  if (result.confidence === null || result.confidence === undefined) return '—'
  return `${Math.round(result.confidence * 100)} %`
}

// secção "Perfil" do detalhe do estudante
// mostra por competência a pontuação, a origem (notas, teste ou ambos), a confiança e as evidências
// com canTakeTests (o próprio estudante) sugere o teste de nível nas competências sem dados
function ProfileSection({ studentId, canTakeTests = false }) {
  // sobe um número sempre que o perfil tem de ser pedido outra vez
  const [reloads, setReloads] = useState(0)
  // guarda também a chave a que o resultado pertence (estudante + recarga)
  // assim nunca se mostra um perfil velho como se fosse o atual
  const [result, setResult] = useState({ key: null, profile: null, error: '' })

  // chave do pedido que devia estar no ecrã neste momento
  const key = `${studentId}:${reloads}`

  // ouve o aviso de que o perfil mudou e pede-o outra vez
  useEffect(() => {
    function handleRefresh(event) {
      // ignora avisos que sejam de outro estudante
      if (Number(event.detail?.studentId) !== Number(studentId)) return
      setReloads((current) => current + 1)
    }

    window.addEventListener(REFRESH_EVENT, handleRefresh)

    return () => {
      window.removeEventListener(REFRESH_EVENT, handleRefresh)
    }
  }, [studentId])

  // vai buscar o perfil ao backend quando o estudante muda ou há uma recarga
  useEffect(() => {
    // fica true se a chave mudar antes da resposta chegar
    // sem isto uma resposta atrasada podia aparecer por cima do perfil novo
    let ignore = false

    async function loadProfile() {
      try {
        const profile = await getStudentProfile(studentId)
        if (!ignore) setResult({ key, profile, error: '' })
      } catch {
        if (ignore) return
        setResult({
          key,
          profile: null,
          error: 'Não foi possível carregar o perfil. Verifique se o backend está ligado.',
        })
      }
    }

    loadProfile()

    return () => {
      ignore = true
    }
  }, [studentId, key])

  // enquanto o resultado guardado não for deste pedido, ainda estamos a carregar
  const loading = result.key !== key
  // o backend manda as competências dentro de "profiles", indexadas pelo nome
  const profiles = result.profile?.profiles ?? {}
  // competências sem pontuação (null quer dizer que não há dados)
  const withoutData = COMPETENCIES.filter(({ key: name }) => {
    const score = profiles[name]?.score
    return score === null || score === undefined
  })

  return (
    <section data-testid="profile">
      <h3>Perfil</h3>

      {/* só aparece enquanto espera pela resposta */}
      {loading && <p role="status" className="muted">A carregar...</p>}

      {/* só aparece se não conseguiu carregar o perfil */}
      {!loading && result.error && <p role="alert" className="alert alert--danger">{result.error}</p>}

      {/* só aparece depois de o perfil chegar */}
      {!loading && result.profile && (
        <table>
          <thead>
          <tr>
            <th>Competência</th>
            <th>Pontuação</th>
            <th>Origem</th>
            <th>Confiança</th>
            <th>Evidências</th>
          </tr>
          </thead>
          <tbody>
          {/* uma linha por competência, mesmo as que ainda não têm dados */}
          {COMPETENCIES.map(({ key: name, label }) => {
            const competency = profiles[name]

            return (
              <tr key={name}>
                <td>{label}</td>
                <td>{formatScore(competency?.score)}</td>
                <td>{formatSource(competency)}</td>
                <td>{formatConfidence(competency)}</td>
                <td>{competency?.evidenceCount ?? 0}</td>
              </tr>
            )
          })}
          </tbody>
        </table>
      )}
      {/* o mesmo perfil em gráfico: uma competência sem dados não tem ponto e diz "sem dados" */}
      {!loading && result.profile && (
        <RadarChart
          label="Perfil de competências"
          axes={COMPETENCIES.map(({ key: name, label }) => ({
            key: name,
            label,
            value: profiles[name]?.score ?? null,
          }))}
        />
      )}
      {/* próximos passos: o teste de nível das competências que ainda não têm dados */}
      {!loading && result.profile && canTakeTests && withoutData.length > 0 && (
        <>
          <h4>Próximos passos</h4>
          <ul>
            {withoutData.map(({ key: name, label }) => (
              <li key={name}>
                <Link to={`/students/${studentId}/tests/${name}`}>
                  Fazer o teste de nível de {label}
                </Link>
              </li>
            ))}
          </ul>
        </>
      )}
    </section>
  )
}

export default ProfileSection
