import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import App from './App'
import { getHealth } from './api/health'
import { listStudents } from './api/students'
import { clearSession, saveSession } from './auth/session'

// as páginas chamam a api, por isso trocamos as funções por versões falsas
vi.mock('./api/health', () => ({
  getHealth: vi.fn(),
}))

vi.mock('./api/students', () => ({
  listStudents: vi.fn(),
}))

afterEach(() => {
  cleanup()
  clearSession()
})

// o app precisa de um router à volta, por isso usamos o memoryrouter
// que deixa escolher o endereço em que o teste começa
function renderAt(path) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <App />
    </MemoryRouter>
  )
}

describe('App', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    // as rotas são protegidas: os testes correm como Serviços Académicos
    saveSession({
      token: 'abc',
      user: { id: 1, username: 'admin', role: 'SERVICOS_ACADEMICOS', studentId: null },
    })
    listStudents.mockResolvedValue([])
    getHealth.mockResolvedValue({ status: 'UP', database: 'UP' })
  })

  it('tem como primeiro elemento um link para saltar o menu e ir para o conteúdo', () => {
    renderAt('/students')

    const skip = screen.getByRole('link', { name: 'Saltar para o conteúdo' })
    const links = screen.getAllByRole('link')

    expect(links[0]).toBe(skip)
    expect(skip.getAttribute('href')).toBe('#conteudo')
    expect(screen.getByRole('main').getAttribute('id')).toBe('conteudo')
  })

  it('cada página tem o seu título no separador', () => {
    renderAt('/health')

    expect(document.title).toBe('Estado do sistema · StudyMatch')
  })

  it('apresenta o nome StudyMatch', () => {
    renderAt('/students')

    expect(screen.getByRole('heading', { name: 'StudyMatch' })).toBeTruthy()
  })

  it('redireciona a raiz para a lista de estudantes', async () => {
    renderAt('/')

    expect(await screen.findByRole('heading', { name: 'Estudantes' })).toBeTruthy()
  })

  it('apresenta o estado do sistema em /health', async () => {
    renderAt('/health')

    expect(await screen.findByText('Aplicação: UP')).toBeTruthy()
  })

  it('apresenta o formulário de criação em /students/new', () => {
    renderAt('/students/new')

    expect(screen.getByRole('heading', { name: 'Novo estudante' })).toBeTruthy()
  })
})
