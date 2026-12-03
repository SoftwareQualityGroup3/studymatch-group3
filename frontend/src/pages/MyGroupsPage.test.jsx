import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { listMyGroups } from '../api/groups'
import MyGroupsPage from './MyGroupsPage'

vi.mock('../api/groups', () => ({ listMyGroups: vi.fn() }))

afterEach(cleanup)

const GROUP = {
  contextId: 1,
  contextName: 'Projeto de Software',
  generationId: 10,
  generatedAt: '2026-12-03T10:00:00Z',
  groupNumber: 2,
  memberNames: ['Ana', 'Rui', 'Marta'],
  coveredCompetencies: ['PROGRAMMING', 'DATABASES'],
}

describe('MyGroupsPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('mostra o contexto, o número do grupo, os colegas e as competências', async () => {
    listMyGroups.mockResolvedValue([GROUP])

    render(<MyGroupsPage />)

    expect(await screen.findByText('Projeto de Software: grupo 2')).toBeTruthy()
    expect(screen.getByText('Ana')).toBeTruthy()
    expect(screen.getByText('Rui')).toBeTruthy()
    expect(screen.getByText('Marta')).toBeTruthy()
    // as competências aparecem com o nome em português
    expect(screen.getByText('Programação')).toBeTruthy()
    expect(screen.getByText('Bases de dados')).toBeTruthy()
  })

  it('mostra um bloco por grupo quando há vários contextos', async () => {
    listMyGroups.mockResolvedValue([
      GROUP,
      { ...GROUP, contextId: 2, contextName: 'Bases de Dados', generationId: 11, groupNumber: 1 },
    ])

    render(<MyGroupsPage />)

    expect(await screen.findByText('Projeto de Software: grupo 2')).toBeTruthy()
    expect(screen.getByText('Bases de Dados: grupo 1')).toBeTruthy()
  })

  it('mostra uma mensagem quando ainda não há grupos', async () => {
    listMyGroups.mockResolvedValue([])

    render(<MyGroupsPage />)

    expect(await screen.findByText('Ainda não tem nenhum grupo atribuído.')).toBeTruthy()
  })

  it('avisa quando o grupo não tem competências fortes', async () => {
    listMyGroups.mockResolvedValue([{ ...GROUP, coveredCompetencies: [] }])

    render(<MyGroupsPage />)

    expect(await screen.findByText('Sem competências fortes identificadas.')).toBeTruthy()
  })

  it('mostra o aviso de erro se o pedido falhar', async () => {
    listMyGroups.mockRejectedValue(new Error('falhou'))

    render(<MyGroupsPage />)

    expect((await screen.findByRole('alert')).textContent).toBe(
      'Não foi possível carregar os seus grupos.'
    )
  })

  it('mostra "A carregar..." enquanto espera pela resposta', () => {
    listMyGroups.mockReturnValue(new Promise(() => {}))

    render(<MyGroupsPage />)

    expect(screen.getByText('A carregar...')).toBeTruthy()
  })
})
