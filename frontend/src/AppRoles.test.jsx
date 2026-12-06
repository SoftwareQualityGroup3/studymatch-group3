import { act, cleanup, fireEvent, render, screen, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import App from './App'
import { UNAUTHORIZED_EVENT } from './api/http'
import { clearSession, loadSession, saveSession } from './auth/session'

// as páginas tratam dos seus dados; aqui só interessa saber quem as consegue abrir
vi.mock('./pages/StudentListPage', () => ({ default: () => <p>Lista de estudantes</p> }))
vi.mock('./pages/StudentDetailPage', () => ({ default: () => <p>Detalhe do estudante</p> }))
vi.mock('./pages/StudentCreatePage', () => ({ default: () => <p>Criar estudante</p> }))
vi.mock('./pages/StudentEditPage', () => ({ default: () => <p>Editar estudante</p> }))
vi.mock('./pages/MyGroupsPage', () => ({ default: () => <p>Os meus grupos (página)</p> }))
vi.mock('./pages/LevelTestPage', () => ({ default: () => <p>Teste de nível (página)</p> }))
vi.mock('./pages/GroupGenerationPage', () => ({ default: () => <p>Geração de grupos</p> }))
vi.mock('./components/LevelTestsSection', () => ({
  default: ({ studentId }) => <p>Testes de nível do estudante {studentId}</p>,
}))
vi.mock('./pages/ContextListPage', () => ({ default: () => <p>Lista de contextos</p> }))
vi.mock('./pages/ContextCreatePage', () => ({ default: () => <p>Criar contexto</p> }))
vi.mock('./pages/HealthPage', () => ({ default: () => <p>Estado do sistema</p> }))

const STUDENT = { id: 2, username: 'ana', role: 'ESTUDANTE', studentId: 7 }
const TEACHER = { id: 3, username: 'rui', role: 'DOCENTE', studentId: null }
const SERVICES = { id: 1, username: 'admin', role: 'SERVICOS_ACADEMICOS', studentId: null }

afterEach(() => {
  cleanup()
  clearSession()
})

// começa com a sessão do papel indicado (ou sem sessão) no endereço indicado
function renderAs(user, path = '/') {
  if (user) saveSession({ token: 'abc', user })
  return render(
    <MemoryRouter initialEntries={[path]}>
      <App />
    </MemoryRouter>
  )
}

// nomes das ligações que estão no menu
function menuLinks() {
  // só os links do menu principal (o link para saltar o menu não conta)
  const menu = screen.getByRole('navigation', { name: 'Menu principal' })
  return within(menu).getAllByRole('link').map((link) => link.textContent)
}

describe('rotas e menus por papel', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('sem sessão manda qualquer página protegida para o login', async () => {
    renderAs(null, '/students')

    expect(await screen.findByRole('heading', { name: 'Entrar' })).toBeTruthy()
  })

  it('o estudante vê o seu menu e a raiz leva ao seu estudante', async () => {
    renderAs(STUDENT, '/')

    expect(await screen.findByText('Detalhe do estudante')).toBeTruthy()
    expect(menuLinks()).toEqual(['O meu perfil', 'Testes de nível', 'Os meus grupos', 'Estado do sistema'])
    expect(screen.getByText('ana (Estudante)')).toBeTruthy()
  })

  it('o estudante abre "Os meus grupos"', async () => {
    renderAs(STUDENT, '/my-groups')

    expect(await screen.findByText('Os meus grupos (página)')).toBeTruthy()
  })

  it('o docente e os Serviços Académicos não abrem "Os meus grupos"', () => {
    renderAs(TEACHER, '/my-groups')
    expect(screen.getByRole('heading', { name: 'Sem permissão' })).toBeTruthy()

    cleanup()
    renderAs(SERVICES, '/my-groups')
    expect(screen.getByRole('heading', { name: 'Sem permissão' })).toBeTruthy()
  })

  it('o estudante não abre a lista nem a criação de estudantes', () => {
    renderAs(STUDENT, '/students/new')

    expect(screen.getByRole('heading', { name: 'Sem permissão' })).toBeTruthy()
  })

  it('um estudante sem estudante associado vê um aviso e só tem "Os meus grupos" no menu', () => {
    renderAs({ ...STUDENT, studentId: null }, '/')

    expect(screen.getByRole('alert').textContent).toContain('não está ligada a nenhum estudante')
    expect(menuLinks()).toEqual(['Os meus grupos', 'Estado do sistema'])
  })

  it('o docente vê a lista mas não cria estudantes', async () => {
    renderAs(TEACHER, '/students')

    expect(await screen.findByText('Lista de estudantes')).toBeTruthy()
    expect(menuLinks()).toEqual(['Estudantes', 'Contextos', 'Estado do sistema'])

    cleanup()
    renderAs(TEACHER, '/students/new')
    expect(screen.getByRole('heading', { name: 'Sem permissão' })).toBeTruthy()
  })

  it('o docente abre os contextos e a criação de contexto', async () => {
    renderAs(TEACHER, '/contexts')
    expect(await screen.findByText('Lista de contextos')).toBeTruthy()

    cleanup()
    renderAs(TEACHER, '/contexts/new')
    expect(await screen.findByText('Criar contexto')).toBeTruthy()
  })

  it('o estudante e os Serviços Académicos não abrem os contextos', () => {
    renderAs(STUDENT, '/contexts')
    expect(screen.getByRole('heading', { name: 'Sem permissão' })).toBeTruthy()

    cleanup()
    renderAs(SERVICES, '/contexts/new')
    expect(screen.getByRole('heading', { name: 'Sem permissão' })).toBeTruthy()
  })

  it('o estudante abre "Testes de nível" com os testes do seu estudante', async () => {
    renderAs(STUDENT, '/my-tests')

    expect(await screen.findByText('Testes de nível do estudante 7')).toBeTruthy()
  })

  it('um estudante sem estudante associado vê um aviso em "Testes de nível"', () => {
    renderAs({ ...STUDENT, studentId: null }, '/my-tests')

    expect(screen.getByRole('alert').textContent).toContain('não está ligada a nenhum estudante')
  })

  it('o docente e os Serviços Académicos não abrem "Testes de nível"', () => {
    renderAs(TEACHER, '/my-tests')
    expect(screen.getByRole('heading', { name: 'Sem permissão' })).toBeTruthy()

    cleanup()
    renderAs(SERVICES, '/my-tests')
    expect(screen.getByRole('heading', { name: 'Sem permissão' })).toBeTruthy()
  })

  it('o estudante abre os seus testes de nível', async () => {
    renderAs(STUDENT, '/students/7/tests/JAVA')

    expect(await screen.findByText('Teste de nível (página)')).toBeTruthy()
  })

  it('o docente e os Serviços Académicos não abrem os testes de nível', () => {
    renderAs(TEACHER, '/students/7/tests/JAVA')
    expect(screen.getByRole('heading', { name: 'Sem permissão' })).toBeTruthy()

    cleanup()
    renderAs(SERVICES, '/students/7/tests/JAVA')
    expect(screen.getByRole('heading', { name: 'Sem permissão' })).toBeTruthy()
  })

  it('o docente e os Serviços Académicos abrem a geração de grupos de um contexto', async () => {
    renderAs(TEACHER, '/grouping-contexts/9/groups')
    expect(await screen.findByText('Geração de grupos')).toBeTruthy()

    cleanup()
    renderAs(SERVICES, '/grouping-contexts/9/groups')
    expect(await screen.findByText('Geração de grupos')).toBeTruthy()
  })

  it('o estudante não abre a geração de grupos', () => {
    renderAs(STUDENT, '/grouping-contexts/9/groups')

    expect(screen.getByRole('heading', { name: 'Sem permissão' })).toBeTruthy()
  })

  it('sem sessão a geração de grupos manda para o login', async () => {
    renderAs(null, '/grouping-contexts/9/groups')

    expect(await screen.findByRole('heading', { name: 'Entrar' })).toBeTruthy()
  })

  it('os Serviços Académicos veem estudantes e novo utilizador, e gerem estudantes', async () => {
    renderAs(SERVICES, '/students/new')

    expect(await screen.findByText('Criar estudante')).toBeTruthy()
    expect(menuLinks()).toEqual(['Estudantes', 'Novo utilizador', 'Estado do sistema'])
  })

  it('"Terminar sessão" apaga a sessão e volta ao login', async () => {
    renderAs(SERVICES, '/students')
    await screen.findByText('Lista de estudantes')

    fireEvent.click(screen.getByRole('button', { name: 'Terminar sessão' }))

    expect(await screen.findByRole('heading', { name: 'Entrar' })).toBeTruthy()
    expect(loadSession()).toBeNull()
  })

  it('um 401 do servidor devolve ao login', async () => {
    renderAs(SERVICES, '/students')
    await screen.findByText('Lista de estudantes')

    act(() => {
      window.dispatchEvent(new Event(UNAUTHORIZED_EVENT))
    })

    expect(await screen.findByRole('heading', { name: 'Entrar' })).toBeTruthy()
  })

  it('o estado do sistema abre sem sessão', async () => {
    renderAs(null, '/health')

    expect(await screen.findByText('Estado do sistema', { selector: 'p' })).toBeTruthy()
  })
})
