import { useState } from 'react'
import { createUser } from '../api/users'
import { ROLE_LABELS, ROLES } from '../auth/roles'

// valores de início do formulário
const EMPTY = { username: '', password: '', role: ROLES.STUDENT, studentId: '' }

// só os Serviços Académicos chegam aqui (a rota está protegida)
function CreateUserPage() {
  const [values, setValues] = useState(EMPTY)
  const [error, setError] = useState('')
  const [created, setCreated] = useState('')
  const [submitting, setSubmitting] = useState(false)

  // devolve uma função que atualiza o campo indicado
  const update = (field) => (event) => setValues({ ...values, [field]: event.target.value })

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    setCreated('')
    setSubmitting(true)

    try {
      await createUser({
        username: values.username.trim(),
        password: values.password,
        role: values.role,
        // o estudante associado só existe para o papel ESTUDANTE
        studentId: values.role === ROLES.STUDENT && values.studentId ? Number(values.studentId) : null,
      })
      setCreated(`Utilizador "${values.username.trim()}" criado.`)
      setValues(EMPTY)
    } catch (e) {
      setError(e.message)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <section>
      <h2>Novo utilizador</h2>

      <form onSubmit={handleSubmit}>
        <label>
          Utilizador
          <input value={values.username} onChange={update('username')} maxLength={100} required />
        </label>

        <label>
          Palavra-passe (8 a 72 caracteres)
          <input
            type="password"
            value={values.password}
            onChange={update('password')}
            minLength={8}
            maxLength={72}
            autoComplete="new-password"
            required
          />
        </label>

        <label>
          Papel
          <select value={values.role} onChange={update('role')}>
            {Object.entries(ROLE_LABELS).map(([role, label]) => (
              <option key={role} value={role}>
                {label}
              </option>
            ))}
          </select>
        </label>

        {/* só o estudante tem um estudante associado */}
        {values.role === ROLES.STUDENT && (
          <label>
            Id do estudante (opcional)
            <input type="number" min={1} value={values.studentId} onChange={update('studentId')} />
          </label>
        )}

        {/* só aparece se correu mal */}
        {error && <p role="alert">{error}</p>}
        {/* só aparece se correu bem */}
        {created && <p role="status">{created}</p>}

        <button type="submit" disabled={submitting}>
          {submitting ? 'A criar...' : 'Criar utilizador'}
        </button>
      </form>
    </section>
  )
}

export default CreateUserPage
