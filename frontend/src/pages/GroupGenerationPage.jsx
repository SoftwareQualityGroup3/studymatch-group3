import { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import {
  generateGroups,
  getGeneration,
  listGenerations,
} from '../api/grouping'

const resilienceLabels = {
  GREEN: 'Verde — 2 ou mais membros fortes',
  YELLOW: 'Amarelo — 1 membro forte',
  RED: 'Vermelho — nenhum membro forte',
}

function GroupGenerationPage() {
  const { contextId } = useParams()
  const [generations, setGenerations] = useState([])
  const [generation, setGeneration] = useState(null)
  const [selectedId, setSelectedId] = useState('')
  const [loading, setLoading] = useState(true)
  const [loadingGeneration, setLoadingGeneration] = useState(false)
  const [generating, setGenerating] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true

    async function loadHistory() {
      setLoading(true)
      setError('')

      try {
        const history = await listGenerations(contextId)
        const ordered = [...history].sort(
          (a, b) => new Date(b.generatedAt) - new Date(a.generatedAt),
        )

        if (!active) return
        setGenerations(ordered)

        if (ordered.length > 0) {
          setSelectedId(String(ordered[0].id))
          setLoadingGeneration(true)
          const latest = await getGeneration(ordered[0].id)
          if (active) setGeneration(latest)
        } else {
          setGeneration(null)
          setSelectedId('')
        }
      } catch (err) {
        if (active) setError(err.message)
      } finally {
        if (active) {
          setLoading(false)
          setLoadingGeneration(false)
        }
      }
    }

    loadHistory()
    return () => {
      active = false
    }
  }, [contextId])

  async function selectGeneration(event) {
    const id = event.target.value
    setSelectedId(id)
    setGeneration(null)
    setError('')
    setLoadingGeneration(true)

    try {
      setGeneration(await getGeneration(id))
    } catch (err) {
      setError(err.message)
    } finally {
      setLoadingGeneration(false)
    }
  }

  async function handleGenerate() {
    setGenerating(true)
    setError('')

    try {
      const created = await generateGroups(contextId)
      const history = await listGenerations(contextId)
      const ordered = [...history].sort(
        (a, b) => new Date(b.generatedAt) - new Date(a.generatedAt),
      )
      setGenerations(ordered)

      // Assume que POST devolve a geração criada com o respetivo id.
      const id = created.id
      setSelectedId(String(id))
      setLoadingGeneration(true)
      setGeneration(await getGeneration(id))
    } catch (err) {
      setError(
        err.status === 422
          ? err.message || 'Não foi possível gerar grupos com esta configuração.'
          : err.message,
      )
    } finally {
      setGenerating(false)
      setLoadingGeneration(false)
    }
  }

  return (
    <section>
      <h2>Grupos gerados</h2>

      <button type="button" onClick={handleGenerate} disabled={generating}>
        {generating ? 'A gerar grupos…' : 'Gerar grupos'}
      </button>

      {loading && <p>A carregar o histórico…</p>}
      {error && <p role="alert">{error}</p>}

      {!loading && generations.length === 0 && !error && (
        <p>Ainda não existem gerações para este contexto.</p>
      )}

      {generations.length > 0 && (
        <label>
          Histórico de gerações
          <select value={selectedId} onChange={selectGeneration}>
            {generations.map((item) => (
              <option key={item.id} value={item.id}>
                {new Date(item.generatedAt).toLocaleString('pt-PT')}
              </option>
            ))}
          </select>
        </label>
      )}

      {loadingGeneration && <p>A carregar os grupos…</p>}

      {generation?.groups?.map((group) => (
        <article key={group.number}>
          <h3>Grupo {group.number}</h3>
          <p>Score: {group.score}/100</p>

          <h4>Composição</h4>
          <ul>
            {group.members.map((member) => (
              <li key={member.id}>
                <strong>{member.name}</strong>
                {member.profileSummary?.length > 0 ? (
                  <ul>
                    {member.profileSummary.map((profile) => (
                      <li key={profile.competency}>
                        {profile.competency}: {profile.level}; origem:{' '}
                        {profile.source}; confiança:{' '}
                        {Math.round(profile.confidence * 100)}%
                      </li>
                    ))}
                  </ul>
                ) : (
                  <p>Sem evidência de competências — acolhido neste grupo.</p>
                )}
              </li>
            ))}
          </ul>

          <h4>Contributos para J</h4>
          <ul>
            <li>Troca: {group.scoreTerms.troca}</li>
            <li>Resiliência: {group.scoreTerms.resiliencia}</li>
            <li>Repetição: {group.scoreTerms.repeticao}</li>
          </ul>

          <h4>Mapa de ajuda</h4>
          {group.explanation.helpMap.length === 0 ? (
            <p>Não há relações de ajuda identificadas.</p>
          ) : (
            <ul>
              {group.explanation.helpMap.map((item, index) => (
                <li key={`${item.helperName}-${item.helpedName}-${index}`}>
                  {item.helperName} → {item.helpedName} · {item.competency} · +
                  {item.points}
                </li>
              ))}
            </ul>
          )}

          <h4>Resiliência por competência</h4>
          <ul>
            {group.explanation.resilience.map((item) => (
              <li key={item.competency}>
                {item.competency}: {resilienceLabels[item.status]} (
                {item.strongMembers} membros fortes)
              </li>
            ))}
          </ul>

          {group.explanation.reasons.length > 0 && (
            <>
              <h4>Porquê este grupo?</h4>
              <ul>
                {group.explanation.reasons.map((reason) => (
                  <li key={reason}>{reason}</li>
                ))}
              </ul>
            </>
          )}

          {group.explanation.welcomedStudents.length > 0 && (
            <p>
              Nota de acolhimento: estudantes sem evidência foram distribuídos
              pelo grupo.
            </p>
          )}
        </article>
      ))}
    </section>
  )
}

export default GroupGenerationPage
