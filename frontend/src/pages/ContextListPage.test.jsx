import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { listContexts } from '../api/contexts'
import { ApiError } from '../api/students'
import ContextListPage from './ContextListPage'

vi.mock('../api/contexts', () => ({ listContexts: vi.fn() }))

afterEach(cleanup)

function renderPage(state) {
  return render(
    <MemoryRouter initialEntries={[{ pathname: '/contexts', state }]}>
      <ContextListPage />
    </MemoryRouter>
  )
}

describe('ContextListPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('mostra um contexto por linha com a unidade curricular e o número de estudantes', async () => {
    listContexts.mockResolvedValue([
      { id: 1, name: 'Projeto de Software', courseUnitCode: 'PS', studentIds: [1, 2, 3, 4] },
      { id: 2, name: 'Bases de Dados', courseUnitCode: null, studentIds: [1, 2, 3, 4, 5] },
    ])

    renderPage()

    expect(await screen.findByText('Projeto de Software')).toBeTruthy()
    expect(screen.getByText('PS')).toBeTruthy()
    expect(screen.getByText('4')).toBeTruthy()
    expect(screen.getByText('Bases de Dados')).toBeTruthy()
    // sem unidade curricular aparece um traço
    expect(screen.getByText('—')).toBeTruthy()
    expect(screen.getByText('5')).toBeTruthy()
  })

  it('cada contexto tem a ligação para a geração de grupos', async () => {
    listContexts.mockResolvedValue([{ id: 4, name: 'Projeto', courseUnitCode: null, studentIds: [1, 2, 3, 4] }])

    renderPage()

    const link = await screen.findByRole('link', { name: 'Gerar grupos' })
    expect(link.getAttribute('href')).toBe('/grouping-contexts/4/groups')
  })

  it('tem a ligação para criar um novo contexto', async () => {
    listContexts.mockResolvedValue([])

    renderPage()

    expect(screen.getByRole('link', { name: 'Novo contexto' }).getAttribute('href')).toBe('/contexts/new')
    expect(await screen.findByText('Ainda não tem nenhum contexto.')).toBeTruthy()
  })

  it('mostra "A carregar..." enquanto espera pela resposta', () => {
    listContexts.mockReturnValue(new Promise(() => {}))

    renderPage()

    expect(screen.getByText('A carregar...')).toBeTruthy()
  })

  it('mostra o erro da API', async () => {
    listContexts.mockRejectedValue(new ApiError(403, 'Erro 403 ao contactar a api.'))

    renderPage()

    expect((await screen.findByRole('alert')).textContent).toBe('Erro 403 ao contactar a api.')
  })

  it('confirma a criação de um contexto', async () => {
    listContexts.mockResolvedValue([])

    renderPage({ created: 'Projeto de Software' })

    expect((await screen.findByRole('status')).textContent).toBe('Contexto "Projeto de Software" criado.')
  })
})
