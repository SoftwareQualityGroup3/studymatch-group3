import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import GroupGenerationPage from './GroupGenerationPage'
import {
  generateGroups,
  getGeneration,
  listGenerations,
} from '../api/grouping'

afterEach(() => {
  cleanup()
  vi.clearAllMocks()
})

vi.mock('../api/grouping', () => ({
  generateGroups: vi.fn(),
  getGeneration: vi.fn(),
  listGenerations: vi.fn(),
}))

function renderPage() {
  return render(
    <MemoryRouter initialEntries={['/grouping-contexts/9/groups']}>
      <Routes>
        <Route
          path="/grouping-contexts/:contextId/groups"
          element={<GroupGenerationPage />}
        />
      </Routes>
    </MemoryRouter>,
  )
}

describe('GroupGenerationPage', () => {
  it('mostra uma mensagem quando ainda não existem gerações', async () => {
    listGenerations.mockResolvedValue([])

    renderPage()

    expect(
      await screen.findByText('Ainda não existem gerações para este contexto.'),
    ).toBeTruthy()
  })

  it('mostra os grupos e a explicação da geração', async () => {
    listGenerations.mockResolvedValue([
      { id: 1, generatedAt: '2026-11-28T19:00:00Z' },
    ])
    getGeneration.mockResolvedValue({
      id: 1,
      groups: [{
        number: 1,
        score: 82,
        scoreTerms: { troca: 50, resiliencia: 40, repeticao: -8 },
        members: [{
          id: 3,
          name: 'Ana',
          profileSummary: [{
            competency: 'Bases de Dados',
            level: 'Avançado',
            source: 'Histórico académico',
            confidence: 0.9,
          }],
        }],
        explanation: {
          helpMap: [{
            helperName: 'Ana',
            helpedName: 'Rui',
            competency: 'Bases de Dados',
            points: 6,
          }],
          resilience: [{
            competency: 'Bases de Dados',
            strongMembers: 2,
            status: 'GREEN',
          }],
          reasons: ['Todos ensinam e aprendem.'],
          welcomedStudents: [],
        },
      }],
    })

    renderPage()

    expect(await screen.findByText('Grupo 1')).toBeTruthy()
    expect(screen.getByText(/Ana → Rui/)).toBeTruthy()
    expect(screen.getByText('Todos ensinam e aprendem.')).toBeTruthy()
    expect(screen.getByText(/Bases de Dados: Verde/)).toBeTruthy()
  })

  it('mostra uma mensagem clara se a geração falhar com erro 422', async () => {
    listGenerations.mockResolvedValue([])
    generateGroups.mockRejectedValue({
      status: 422,
      message: 'Não há estudantes suficientes para formar grupos.',
    })

    renderPage()
    fireEvent.click(await screen.findByRole('button', { name: 'Gerar grupos' }))

    const alert = await screen.findByRole('alert')
    expect(alert.textContent).toBe(
      'Não há estudantes suficientes para formar grupos.',
    )
  })
})
