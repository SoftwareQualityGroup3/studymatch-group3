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

// uma geração com um grupo, no formato de GET /api/generations/{id}
function generationWith(resilience) {
  return {
    id: 1,
    contextId: 9,
    generatedAt: '2026-11-28T19:00:00Z',
    strategy: 'TROCA_JUSTA',
    groups: [{
      number: 1,
      score: 82,
      scoreTerms: { troca: 0.5, resiliencia: 0.4, equilibrio: 0.75, repeticao: 0 },
      members: [{
        id: 3,
        name: 'Ana',
        profileSummary: [{
          competency: 'DATABASES',
          level: 16,
          source: 'ACADEMIC',
          confidence: 0.9,
        }],
      }],
      explanation: {
        helpMap: [{
          helperName: 'Ana',
          helpedName: 'Rui',
          competency: 'DATABASES',
          points: 6,
        }],
        resilience,
        reasons: ['Todos ensinam e aprendem.'],
        welcomedStudents: [],
      },
    }],
  }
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
      { id: 1, generatedAt: '2026-11-28T19:00:00Z', strategy: 'TROCA_JUSTA' },
    ])
    getGeneration.mockResolvedValue(generationWith([
      { competency: 'DATABASES', status: 'GREEN', strongMembers: 2 },
    ]))

    renderPage()

    expect(await screen.findByText('Grupo 1')).toBeTruthy()
    expect(screen.getByText(/Ana → Rui · Bases de dados · \+6/)).toBeTruthy()
    expect(screen.getByText(/Bases de dados: 16\/20; origem:/)).toBeTruthy()
    expect(screen.getByText('Notas')).toBeTruthy()
    expect(screen.getByText(/confiança: 90%/)).toBeTruthy()
    expect(screen.getByText('Equilíbrio: 0,75')).toBeTruthy()
    expect(screen.getByText('Todos ensinam e aprendem.')).toBeTruthy()
    expect(screen.getByText(/Verde — 2 ou mais membros fortes/)).toBeTruthy()
  })

  it('mostra o estado amarelo e o vermelho com cor e texto', async () => {
    listGenerations.mockResolvedValue([
      { id: 1, generatedAt: '2026-11-28T19:00:00Z', strategy: 'TROCA_JUSTA' },
    ])
    getGeneration.mockResolvedValue(generationWith([
      { competency: 'MATHEMATICS', status: 'YELLOW', strongMembers: 1 },
      { competency: 'PROGRAMMING', status: 'RED', strongMembers: 0 },
    ]))

    renderPage()

    const yellow = await screen.findByText(/Amarelo — 1 membro forte/)
    const red = screen.getByText(/Vermelho — nenhum membro forte/)
    expect(yellow.textContent).toContain('🟡')
    expect(red.textContent).toContain('🔴')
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
