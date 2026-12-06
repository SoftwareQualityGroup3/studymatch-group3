import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { createContext } from '../api/contexts'
import { listStudents } from '../api/students'
import { groupSizeWarning } from '../contexts/groupSize'

// só o docente chega aqui (a rota está protegida)
function ContextCreatePage() {
  const navigate = useNavigate()

  const [name, setName] = useState('')
  // o que está escrito na caixa e o texto que já foi pesquisado
  const [searchText, setSearchText] = useState('')
  const [query, setQuery] = useState('')

  const [students, setStudents] = useState([])
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState('')

  // ids dos selecionados; ficam guardados mesmo que uma pesquisa nova os esconda da tabela
  const [selected, setSelected] = useState(() => new Set())

  const [submitError, setSubmitError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  // vai buscar os estudantes à abertura e sempre que se pesquisa outra vez
  useEffect(() => {
    let cancelled = false

    async function loadStudents() {
      setLoading(true)
      setLoadError('')
      try {
        const result = await listStudents(query)
        if (!cancelled) setStudents(result)
      } catch (e) {
        if (!cancelled) setLoadError(e.message || 'Não foi possível carregar os estudantes.')
      } finally {
        if (!cancelled) setLoading(false)
      }
    }

    // o void diz que a promessa é ignorada de propósito: os erros já são tratados dentro da função
    void loadStudents()

    // uma resposta antiga não pode apagar a de uma pesquisa mais recente
    return () => {
      cancelled = true
    }
  }, [query])

  const allListedSelected = students.length > 0 && students.every((student) => selected.has(student.id))
  const warning = groupSizeWarning(selected.size)

  function handleSearch(event) {
    event.preventDefault()
    setQuery(searchText.trim())
  }

  function toggleStudent(id) {
    const next = new Set(selected)
    if (next.has(id)) {
      next.delete(id)
    } else {
      next.add(id)
    }
    setSelected(next)
  }

  // marca (ou desmarca) todos os estudantes que estão na tabela
  function toggleAll() {
    const next = new Set(selected)
    for (const student of students) {
      if (allListedSelected) {
        next.delete(student.id)
      } else {
        next.add(student.id)
      }
    }
    setSelected(next)
  }

  async function handleSubmit(event) {
    event.preventDefault()
    setSubmitError('')

    const trimmed = name.trim()
    if (!trimmed) {
      setSubmitError('Indique o nome do contexto.')
      return
    }
    if (selected.size === 0) {
      setSubmitError('Selecione pelo menos um estudante.')
      return
    }

    setSubmitting(true)
    try {
      await createContext({ name: trimmed, studentIds: [...selected] })
      navigate('/contexts', { state: { created: trimmed } })
    } catch (e) {
      setSubmitError(e.message)
      setSubmitting(false)
    }
  }

  return (
    <section>
      <h2>Novo contexto</h2>

      <form className="form form--inline" onSubmit={handleSearch}>
        <label className="field">
          Pesquisar estudantes
          <input
            type="search"
            value={searchText}
            onChange={(event) => setSearchText(event.target.value)}
            placeholder="Nome ou número"
          />
        </label>{' '}
        <button type="submit">Pesquisar</button>
      </form>

      <form onSubmit={handleSubmit}>
        <label className="field">
          Nome do contexto
          <input value={name} onChange={(event) => setName(event.target.value)} maxLength={150} required />
        </label>

        {loading && <p role="status" className="muted">A carregar...</p>}

        {loadError && <p role="alert" className="alert alert--danger">{loadError}</p>}

        {!loading && !loadError && students.length === 0 && (
          <p className="alert">{query ? 'Nenhum estudante encontrado.' : 'Ainda não existem estudantes registados.'}</p>
        )}

        {!loading && !loadError && students.length > 0 && (
          <table>
            <thead>
              <tr>
                <th>
                  <input
                    type="checkbox"
                    aria-label="Selecionar todos"
                    checked={allListedSelected}
                    onChange={toggleAll}
                  />
                </th>
                <th>Número</th>
                <th>Nome</th>
                <th>Curso</th>
                <th>Ano</th>
              </tr>
            </thead>
            <tbody>
              {students.map((student) => (
                <tr key={student.id}>
                  <td>
                    <input
                      type="checkbox"
                      aria-label={`Selecionar ${student.name}`}
                      checked={selected.has(student.id)}
                      onChange={() => toggleStudent(student.id)}
                    />
                  </td>
                  <td>{student.number}</td>
                  <td>{student.name}</td>
                  <td>{student.course ?? '—'}</td>
                  <td>{student.curricularYear}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}

        <p className="muted">Selecionados: {selected.size}</p>

        {/* aviso imediato: aparece logo que o número escolhido não dá grupos de 4 ou 5 */}
        {warning && <p role="status" className="alert alert--warning">{warning}</p>}

        {submitError && <p role="alert" className="alert alert--danger">{submitError}</p>}

        <button type="submit" disabled={submitting}>
          {submitting ? 'A criar...' : 'Criar contexto'}
        </button>
      </form>
    </section>
  )
}

export default ContextCreatePage
