import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { fetchCurrentUser, LoginError } from '../api/auth'
import { AuthProvider } from '../auth/AuthContext'
import { loadSession } from '../auth/session'
import LoginPage from './LoginPage'

// o login chama o servidor, por isso a função é trocada por uma falsa
vi.mock('../api/auth', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchCurrentUser: vi.fn(),
}))

afterEach(() => {
  cleanup()
  sessionStorage.clear()
})

// o login e uma página "casa" para ver para onde o utilizador foi enviado
function renderLogin() {
  return render(
    <MemoryRouter initialEntries={['/login']}>
      <AuthProvider>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/" element={<p>Página inicial</p>} />
        </Routes>
      </AuthProvider>
    </MemoryRouter>
  )
}

function fillAndSubmit(username, password) {
  fireEvent.change(screen.getByLabelText('Utilizador'), { target: { value: username } })
  fireEvent.change(screen.getByLabelText('Palavra-passe'), { target: { value: password } })
  fireEvent.click(screen.getByRole('button', { name: 'Entrar' }))
}

describe('LoginPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('mostra o formulário de login', () => {
    renderLogin()

    expect(screen.getByRole('heading', { name: 'Entrar' })).toBeTruthy()
    expect(screen.getByLabelText('Utilizador')).toBeTruthy()
    expect(screen.getByLabelText('Palavra-passe').type).toBe('password')
  })

  it('com credenciais certas guarda a sessão e vai para a página inicial', async () => {
    const user = { id: 1, username: 'ana', role: 'ESTUDANTE', studentId: 7 }
    fetchCurrentUser.mockResolvedValue(user)
    renderLogin()

    fillAndSubmit('ana', 'segredo123')

    expect(await screen.findByText('Página inicial')).toBeTruthy()
    // o servidor recebeu o token Basic de "ana:segredo123"
    expect(fetchCurrentUser).toHaveBeenCalledWith(btoa('ana:segredo123'))
    expect(loadSession().user).toEqual(user)
  })

  it('com credenciais erradas mostra o erro e não guarda nada', async () => {
    fetchCurrentUser.mockRejectedValue(new LoginError(401, 'Utilizador ou palavra-passe incorretos.'))
    renderLogin()

    fillAndSubmit('ana', 'errada123')

    expect((await screen.findByRole('alert')).textContent).toBe('Utilizador ou palavra-passe incorretos.')
    expect(loadSession()).toBeNull()
    // continua no login e o botão volta a ficar disponível
    expect(screen.getByRole('button', { name: 'Entrar' }).disabled).toBe(false)
  })

  it('se o servidor estiver em baixo mostra essa mensagem', async () => {
    fetchCurrentUser.mockRejectedValue(new LoginError(0, 'Não foi possível contactar o servidor.'))
    renderLogin()

    fillAndSubmit('ana', 'segredo123')

    expect((await screen.findByRole('alert')).textContent).toBe('Não foi possível contactar o servidor.')
  })
})
