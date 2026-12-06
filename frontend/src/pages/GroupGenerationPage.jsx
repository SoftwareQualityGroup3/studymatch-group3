import { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import GroupCard from '../components/GroupCard'
import {
  generateGroups,
  getGeneration,
  listGenerations,
} from '../api/grouping'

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

    // os erros já são tratados dentro da função
    void loadHistory()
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

      // o POST devolve a geração criada, com o respetivo id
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

      <div className="actions">
        <button type="button" onClick={handleGenerate} disabled={generating}>
          {generating ? 'A gerar grupos…' : 'Gerar grupos'}
        </button>
      </div>

      {loading && <p role="status" className="muted">A carregar o histórico…</p>}
      {error && <p role="alert" className="alert alert--danger">{error}</p>}

      {!loading && generations.length === 0 && !error && (
        <p className="alert">Ainda não existem gerações para este contexto.</p>
      )}

      {generations.length > 0 && (
        <label className="field">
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

      {loadingGeneration && <p role="status" className="muted">A carregar os grupos…</p>}

      <div className="stack">
        {generation?.groups?.map((group) => (
          <GroupCard key={group.number} group={group} />
        ))}
      </div>
    </section>
  )
}

export default GroupGenerationPage
