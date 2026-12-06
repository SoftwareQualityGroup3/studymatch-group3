import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createContext } from '../api/contexts'
import { ApiError, listStudents } from '../api/students'
import ContextCreatePage from './ContextCreatePage'

vi.mock('../api/contexts', () => ({ createContext: vi.fn() }))
vi.mock('../api/students', async (importOriginal) => ({
  ...(await importOriginal()),
  listStudents: vi.fn(),
}))

afterEach(cleanup)

// 8 estudantes: o número mínimo para testar um total que dá grupos
const STUDENTS = Array.from({ length: 8 }, (_, index) => ({
  id: index + 1,
  number: `A${index + 1}`,
  name: `Estudante ${index + 1}`,
  course: 'LEI',
  curricularYear: 2,
}))

function renderPage() {
  return render(
    <MemoryRouter initialEntries={['/contexts/new']}>
      <Routes>
        <Route path="/contexts/new" element={<ContextCreatePage />} />
        <Route path="/contexts" element={<p>Lista de contextos</p>} />
      </Routes>
    </MemoryRouter>
  )
}

// marca os estudantes com os números indicados (1 = "Estudante 1")
function select(...numbers) {
  for (const number of numbers) {
    fireEvent.click(screen.getByLabelText(`Selecionar Estudante ${number}`))
  }
}

describe('ContextCreatePage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    listStudents.mockResolvedValue(STUDENTS)
  })

  it('mostra "A carregar..." e depois a tabela de estudantes', async () => {
    renderPage()

    expect(screen.getByText('A carregar...')).toBeTruthy()
    expect(await screen.findByText('Estudante 1')).toBeTruthy()
    expect(screen.getByText('A3')).toBeTruthy()
    expect(screen.getByText('Selecionados: 0')).toBeTruthy()
  })

  it('mostra uma mensagem quando não há estudantes', async () => {
    listStudents.mockResolvedValue([])
    renderPage()

    expect(await screen.findByText('Ainda não existem estudantes registados.')).toBeTruthy()
  })

  it('mostra o erro se os estudantes não carregarem', async () => {
    listStudents.mockRejectedValue(new ApiError(0, 'Não foi possível contactar o servidor.'))
    renderPage()

    expect((await screen.findByRole('alert')).textContent).toBe('Não foi possível contactar o servidor.')
  })

  it('o contador acompanha a seleção de cada estudante', async () => {
    renderPage()
    await screen.findByText('Estudante 1')

    select(1, 2)
    expect(screen.getByText('Selecionados: 2')).toBeTruthy()

    select(2)
    expect(screen.getByText('Selecionados: 1')).toBeTruthy()
  })

  it('"Selecionar todos" marca e desmarca todos os estudantes da tabela', async () => {
    renderPage()
    await screen.findByText('Estudante 1')

    fireEvent.click(screen.getByLabelText('Selecionar todos'))
    expect(screen.getByText('Selecionados: 8')).toBeTruthy()
    expect(screen.getByLabelText('Selecionar todos').checked).toBe(true)

    fireEvent.click(screen.getByLabelText('Selecionar todos'))
    expect(screen.getByText('Selecionados: 0')).toBeTruthy()
  })

  it.each([1, 3, 6, 7])('avisa logo que %i selecionados não dão grupos', async (total) => {
    renderPage()
    await screen.findByText('Estudante 1')

    select(...Array.from({ length: total }, (_, index) => index + 1))

    expect(screen.getByRole('status').textContent).toContain('não é possível')
  })

  it('não avisa com 0 nem com um total que dá grupos de 4 ou 5', async () => {
    renderPage()
    await screen.findByText('Estudante 1')
    expect(screen.queryByRole('status')).toBeNull()

    select(1, 2, 3, 4)
    expect(screen.queryByRole('status')).toBeNull()

    select(5)
    expect(screen.queryByRole('status')).toBeNull()
  })

  it('o aviso desaparece quando o número passa a servir', async () => {
    renderPage()
    await screen.findByText('Estudante 1')

    select(1, 2, 3)
    expect(screen.getByRole('status')).toBeTruthy()

    select(4)
    expect(screen.queryByRole('status')).toBeNull()
  })

  it('pesquisa no backend com o texto escrito', async () => {
    renderPage()
    await screen.findByText('Estudante 1')

    fireEvent.change(screen.getByLabelText('Pesquisar estudantes'), { target: { value: ' ana ' } })
    fireEvent.click(screen.getByRole('button', { name: 'Pesquisar' }))

    await waitFor(() => expect(listStudents).toHaveBeenLastCalledWith('ana'))
  })

  it('a pesquisa sem resultados avisa e a seleção anterior fica guardada', async () => {
    renderPage()
    await screen.findByText('Estudante 1')
    select(1, 2)

    listStudents.mockResolvedValue([])
    fireEvent.change(screen.getByLabelText('Pesquisar estudantes'), { target: { value: 'zzz' } })
    fireEvent.click(screen.getByRole('button', { name: 'Pesquisar' }))

    expect(await screen.findByText('Nenhum estudante encontrado.')).toBeTruthy()
    expect(screen.getByText('Selecionados: 2')).toBeTruthy()
  })

  it('cria o contexto com o nome e os ids selecionados e volta à lista', async () => {
    createContext.mockResolvedValue({ id: 9 })
    renderPage()
    await screen.findByText('Estudante 1')

    fireEvent.change(screen.getByLabelText('Nome do contexto'), { target: { value: ' Projeto de Software ' } })
    select(1, 2, 3, 4)
    fireEvent.click(screen.getByRole('button', { name: 'Criar contexto' }))

    expect(await screen.findByText('Lista de contextos')).toBeTruthy()
    expect(createContext).toHaveBeenCalledWith({ name: 'Projeto de Software', studentIds: [1, 2, 3, 4] })
  })

  it('pede o nome antes de enviar', async () => {
    renderPage()
    await screen.findByText('Estudante 1')

    select(1, 2, 3, 4)
    fireEvent.submit(screen.getByRole('button', { name: 'Criar contexto' }).closest('form'))

    expect((await screen.findByRole('alert')).textContent).toBe('Indique o nome do contexto.')
    expect(createContext).not.toHaveBeenCalled()
  })

  it('pede pelo menos um estudante antes de enviar', async () => {
    renderPage()
    await screen.findByText('Estudante 1')

    fireEvent.change(screen.getByLabelText('Nome do contexto'), { target: { value: 'Projeto' } })
    fireEvent.click(screen.getByRole('button', { name: 'Criar contexto' }))

    expect((await screen.findByRole('alert')).textContent).toBe('Selecione pelo menos um estudante.')
    expect(createContext).not.toHaveBeenCalled()
  })

  it('mostra o erro da API e mantém o formulário e a seleção', async () => {
    createContext.mockRejectedValue(new ApiError(409, 'Já existe um contexto com este nome.'))
    renderPage()
    await screen.findByText('Estudante 1')

    fireEvent.change(screen.getByLabelText('Nome do contexto'), { target: { value: 'Projeto' } })
    select(1, 2, 3, 4)
    fireEvent.click(screen.getByRole('button', { name: 'Criar contexto' }))

    expect((await screen.findByRole('alert')).textContent).toBe('Já existe um contexto com este nome.')
    expect(screen.getByLabelText('Nome do contexto').value).toBe('Projeto')
    expect(screen.getByText('Selecionados: 4')).toBeTruthy()
    // o botão volta a ficar ativo para tentar outra vez
    expect(screen.getByRole('button', { name: 'Criar contexto' }).disabled).toBe(false)
  })
})
