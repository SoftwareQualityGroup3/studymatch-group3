import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it } from 'vitest'
import App from './App'
import { clearSession, saveSession } from './auth/session'

afterEach(() => {
  cleanup()
  clearSession()
})

function renderAs(role) {
  saveSession({ token: 'abc', user: { id: 1, username: 'x', role, studentId: null } })
  return render(
    <MemoryRouter initialEntries={['/users/new']}>
      <App />
    </MemoryRouter>
  )
}

describe('criação de utilizadores', () => {
  it('os Serviços Académicos abrem o formulário', () => {
    renderAs('SERVICOS_ACADEMICOS')

    expect(screen.getByRole('heading', { name: 'Novo utilizador' })).toBeTruthy()
  })

  it('o docente não abre o formulário', () => {
    renderAs('DOCENTE')

    expect(screen.getByRole('heading', { name: 'Sem permissão' })).toBeTruthy()
  })

  it('o estudante não abre o formulário', () => {
    renderAs('ESTUDANTE')

    expect(screen.getByRole('heading', { name: 'Sem permissão' })).toBeTruthy()
  })
})
