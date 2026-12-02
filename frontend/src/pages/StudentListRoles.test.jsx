import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { listStudents } from '../api/students'
import { clearSession, saveSession } from '../auth/session'
import StudentListPage from './StudentListPage'

vi.mock('../api/students', () => ({ listStudents: vi.fn() }))

afterEach(() => {
  cleanup()
  clearSession()
})

// abre a lista como o utilizador indicado
async function openAs(role) {
  saveSession({ token: 'abc', user: { id: 1, username: 'x', role, studentId: null } })
  render(
    <MemoryRouter>
      <StudentListPage />
    </MemoryRouter>
  )
  await screen.findByRole('link', { name: 'Ana' })
}

describe('lista de estudantes por papel', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    // o docente recebe a lista sem email (ver ADR-006)
    listStudents.mockResolvedValue([
      { id: 1, number: '100', name: 'Ana', course: 'LEI', curricularYear: 2 },
    ])
  })

  it('o docente vê a lista mas não tem o link para criar estudantes', async () => {
    await openAs('DOCENTE')

    expect(screen.queryByRole('link', { name: 'Novo estudante' })).toBeNull()
  })

  it('os Serviços Académicos têm o link para criar estudantes', async () => {
    await openAs('SERVICOS_ACADEMICOS')

    expect(screen.getByRole('link', { name: 'Novo estudante' }).getAttribute('href')).toBe('/students/new')
  })
})
