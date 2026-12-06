import { useState } from 'react'
import { createUser } from '../api/users'
import { ROLE_LABELS, ROLES } from '../auth/roles'

// valores de início do formulário
const EMPTY = { username: '', password: '', role: ROLES.STUDENT, studentId: '' }

// campos que o backend pode recusar com uma mensagem própria
const FIELDS = ['username', 'password', 'role', 'studentId']

// erro de um campo, ligado à caixa para os leitores de ecrã
function FieldError({ name, message }) {
  return message ? (
    <p id={`${name}-error`} className="field-error">
      {message}
    </p>
  ) : null
}

// só os Serviços Académicos chegam aqui (a rota está protegida)
function CreateUserPage() {
  const [values, setValues] = useState(EMPTY)
  const [error, setError] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})
  const [created, setCreated] = useState('')
  const [submitting, setSubmitting] = useState(false)

  // devolve uma função que atualiza o campo indicado
  const update = (field) => (event) => setValues({ ...values, [field]: event.target.value })

  // liga a caixa à mensagem de erro do seu campo
  const invalid = (name) =>
    fieldErrors[name] ? { 'aria-invalid': 'true', 'aria-describedby': `${name}-error` } : {}

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    setFieldErrors({})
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
      const errors = e.fieldErrors ?? {}
      setFieldErrors(errors)
      // o erro geral só aparece quando nenhum campo tem erro próprio
      setError(FIELDS.some((field) => errors[field]) ? '' : e.message)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <section>
      <h2>Novo utilizador</h2>

      <form className="form" onSubmit={handleSubmit}>
        <div className="form-field">
          <label htmlFor="username">Utilizador</label>
          <input
            id="username"
            value={values.username}
            onChange={update('username')}
            maxLength={100}
            required
            {...invalid('username')}
          />
          <FieldError name="username" message={fieldErrors.username} />
        </div>

        <div className="form-field">
          <label htmlFor="password">Palavra-passe (8 a 72 caracteres)</label>
          <input
            id="password"
            type="password"
            value={values.password}
            onChange={update('password')}
            minLength={8}
            maxLength={72}
            autoComplete="new-password"
            required
            {...invalid('password')}
          />
          <FieldError name="password" message={fieldErrors.password} />
        </div>

        <div className="form-field">
          <label htmlFor="role">Papel</label>
          <select id="role" value={values.role} onChange={update('role')} {...invalid('role')}>
            {Object.entries(ROLE_LABELS).map(([role, label]) => (
              <option key={role} value={role}>
                {label}
              </option>
            ))}
          </select>
          <FieldError name="role" message={fieldErrors.role} />
        </div>

        {/* só o estudante tem um estudante associado */}
        {values.role === ROLES.STUDENT && (
          <div className="form-field">
            <label htmlFor="studentId">Id do estudante (opcional)</label>
            <input
              id="studentId"
              type="number"
              min={1}
              value={values.studentId}
              onChange={update('studentId')}
              {...invalid('studentId')}
            />
            <FieldError name="studentId" message={fieldErrors.studentId} />
          </div>
        )}

        {/* só aparece se correu mal e o erro não é de um campo */}
        {error && <p role="alert" className="alert alert--danger">{error}</p>}
        {/* só aparece se correu bem */}
        {created && <p role="status" className="alert alert--success">{created}</p>}

        <button type="submit" disabled={submitting}>
          {submitting ? 'A criar...' : 'Criar utilizador'}
        </button>
      </form>
    </section>
  )
}

export default CreateUserPage
