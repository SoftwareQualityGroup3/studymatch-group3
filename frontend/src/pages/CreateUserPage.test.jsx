import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { ApiError } from '../api/students'
import { createUser } from '../api/users'
import CreateUserPage from './CreateUserPage'

vi.mock('../api/users', () => ({ createUser: vi.fn() }))

afterEach(() => {
  cleanup()
})

function fill(label, value) {
  fireEvent.change(screen.getByLabelText(label), { target: { value } })
}

describe('CreateUserPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('mostra o campo do estudante só para o papel Estudante', () => {
    render(<CreateUserPage />)

    expect(screen.getByLabelText('Id do estudante (opcional)')).toBeTruthy()

    fireEvent.change(screen.getByLabelText('Papel'), { target: { value: 'DOCENTE' } })

    expect(screen.queryByLabelText('Id do estudante (opcional)')).toBeNull()
  })

  it('envia os dados e mostra a confirmação', async () => {
    createUser.mockResolvedValue({ id: 5 })
    render(<CreateUserPage />)

    fill('Utilizador', ' ana ')
    fill('Palavra-passe (8 a 72 caracteres)', 'segredo123')
    fill('Id do estudante (opcional)', '7')
    fireEvent.click(screen.getByRole('button', { name: 'Criar utilizador' }))

    // o nome vai sem espaços e o id vai como número
    expect(await screen.findByText('Utilizador "ana" criado.')).toBeTruthy()
    expect(createUser).toHaveBeenCalledWith({
      username: 'ana',
      password: 'segredo123',
      role: 'ESTUDANTE',
      studentId: 7,
    })
    // o formulário fica limpo para o utilizador seguinte
    expect(screen.getByLabelText('Utilizador').value).toBe('')
  })

  it('para um docente não envia estudante', async () => {
    createUser.mockResolvedValue({ id: 6 })
    render(<CreateUserPage />)

    fill('Utilizador', 'rui')
    fill('Palavra-passe (8 a 72 caracteres)', 'segredo123')
    fireEvent.change(screen.getByLabelText('Papel'), { target: { value: 'DOCENTE' } })
    fireEvent.click(screen.getByRole('button', { name: 'Criar utilizador' }))

    await waitFor(() => expect(createUser).toHaveBeenCalled())
    expect(createUser).toHaveBeenCalledWith({
      username: 'rui',
      password: 'segredo123',
      role: 'DOCENTE',
      studentId: null,
    })
  })

  it('mostra o erro de um campo junto desse campo', async () => {
    createUser.mockRejectedValue(
      new ApiError(400, 'A palavra-passe é demasiado comum.', {
        password: 'A palavra-passe é demasiado comum.',
      }),
    )
    render(<CreateUserPage />)

    fill('Utilizador', 'ana')
    fill('Palavra-passe (8 a 72 caracteres)', 'segredo123')
    fireEvent.click(screen.getByRole('button', { name: 'Criar utilizador' }))

    // o erro aparece uma só vez, junto do campo, e não como erro geral do formulário
    expect(await screen.findByText('A palavra-passe é demasiado comum.')).toBeTruthy()
    expect(screen.getByLabelText('Palavra-passe (8 a 72 caracteres)').getAttribute('aria-invalid')).toBe('true')
    expect(screen.queryByRole('alert')).toBeNull()
  })

  it('mostra o erro do servidor e não limpa o formulário', async () => {
    createUser.mockRejectedValue(new ApiError(409, 'Já existe um utilizador com este nome.'))
    render(<CreateUserPage />)

    fill('Utilizador', 'ana')
    fill('Palavra-passe (8 a 72 caracteres)', 'segredo123')
    fireEvent.click(screen.getByRole('button', { name: 'Criar utilizador' }))

    expect((await screen.findByRole('alert')).textContent).toBe('Já existe um utilizador com este nome.')
    expect(screen.getByLabelText('Utilizador').value).toBe('ana')
  })
})
