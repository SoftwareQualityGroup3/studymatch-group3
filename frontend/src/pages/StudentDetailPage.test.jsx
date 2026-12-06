import { cleanup, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import StudentDetailPage from './StudentDetailPage'
import { ApiError, getStudent, getStudentProfile } from '../api/students'
import { listAcademicRecords, listCourseUnits } from '../api/academicRecords'
import { listTests } from '../api/levelTests'
import { clearSession, saveSession } from '../auth/session'

vi.mock('../api/students', async (importOriginal) => ({
  ...(await importOriginal()),
  getStudent: vi.fn(),
  getStudentProfile: vi.fn(),
}))

vi.mock('../api/levelTests', () => ({
  listTests: vi.fn(),
}))

vi.mock('../api/academicRecords', () => ({
  listAcademicRecords: vi.fn(),
  listCourseUnits: vi.fn(),
  createAcademicRecord: vi.fn(),
}))

afterEach(() => {
  cleanup()
  clearSession()
})

// a página lê o id do endereço, por isso precisa de estar dentro de uma rota com :id
function renderAt(path) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <Routes>
        <Route path="/students/:id" element={<StudentDetailPage />} />
      </Routes>
    </MemoryRouter>
  )
}

describe('StudentDetailPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    // por omissão os testes correm como Serviços Académicos, que veem todos os controlos
    saveSession({
      token: 'abc',
      user: { id: 1, username: 'admin', role: 'SERVICOS_ACADEMICOS', studentId: null },
    })
    // o perfil também é pedido quando o detalhe abre
    // fica a carregar para não mexer no resto do que estes testes verificam
    getStudentProfile.mockReturnValue(new Promise(() => {}))
    // o histórico académico também carrega ao abrir o detalhe
    listAcademicRecords.mockResolvedValue([])
    listCourseUnits.mockResolvedValue([])
    // os testes de nível só carregam para o próprio estudante
    listTests.mockReturnValue(new Promise(() => {}))
  })

  it('apresenta os dados do estudante e a ligação para editar', async () => {
    getStudent.mockResolvedValue({
      id: 4,
      number: '100',
      name: 'Ana Silva',
      email: 'ana@isep.ipp.pt',
      course: 'LEI',
      curricularYear: 2,
    })

    renderAt('/students/4')

    expect(screen.getByText('A carregar...')).toBeTruthy()

    expect(
      await screen.findByRole('heading', { name: 'Ana Silva' })
    ).toBeTruthy()

    expect(getStudent).toHaveBeenCalledWith('4')

    expect(
      screen.getByText('ana@isep.ipp.pt')
    ).toBeTruthy()

    expect(
      screen.getByText('LEI')
    ).toBeTruthy()

    expect(
      screen.getByRole('link', { name: 'Editar' }).getAttribute('href')
    ).toBe('/students/4/edit')
  })

  it('mostra a secção do histórico académico e pede os resultados do estudante', async () => {
    getStudent.mockResolvedValue({ id: 4, number: '100', name: 'Ana', curricularYear: 1 })

    renderAt('/students/4')

    await screen.findByRole('heading', { name: 'Ana' })
    expect(screen.getByRole('heading', { name: 'Histórico académico' })).toBeTruthy()
    await waitFor(() => expect(listAcademicRecords).toHaveBeenCalledWith(4))
  })

  it('mostra a secção do perfil e pede o perfil do estudante', async () => {
    getStudent.mockResolvedValue({ id: 4, number: '100', name: 'Ana', curricularYear: 1 })

    renderAt('/students/4')

    await screen.findByRole('heading', { name: 'Ana' })
    expect(screen.getByRole('heading', { name: 'Perfil' })).toBeTruthy()
    await waitFor(() => expect(getStudentProfile).toHaveBeenCalledWith(4))
  })

  it('o próprio estudante vê os testes de nível e já não vê a autoavaliação', async () => {
    saveSession({
      token: 'abc',
      user: { id: 9, username: 'ana', role: 'ESTUDANTE', studentId: 4 },
    })
    getStudent.mockResolvedValue({ id: 4, number: '100', name: 'Ana', curricularYear: 1 })

    renderAt('/students/4')

    await screen.findByRole('heading', { name: 'Ana' })
    expect(screen.getByRole('heading', { name: 'Testes de nível' })).toBeTruthy()
    await waitFor(() => expect(listTests).toHaveBeenCalledWith(4))
    expect(screen.queryByRole('heading', { name: 'Autoavaliação' })).toBeNull()
  })

  it('quem não é o próprio estudante não vê os testes de nível', async () => {
    getStudent.mockResolvedValue({ id: 4, number: '100', name: 'Ana', curricularYear: 1 })

    renderAt('/students/4')

    await screen.findByRole('heading', { name: 'Ana' })
    expect(screen.queryByRole('heading', { name: 'Testes de nível' })).toBeNull()
    expect(screen.queryByRole('heading', { name: 'Autoavaliação' })).toBeNull()
    expect(listTests).not.toHaveBeenCalled()
  })

  it('mostra um traço nos campos opcionais vazios', async () => {
    getStudent.mockResolvedValue({
      id: 4,
      number: '100',
      name: 'Ana',
      email: null,
      course: null,
      curricularYear: 1,
    })

    renderAt('/students/4')

    await screen.findByRole('heading', { name: 'Ana' })

    expect(
      screen.getAllByText('—')
    ).toHaveLength(2)
  })

  it('diz que o estudante não foi encontrado num 404', async () => {
    getStudent.mockRejectedValue(
      new ApiError(404, 'Estudante não encontrado.')
    )

    renderAt('/students/99')

    expect(
      (await screen.findByRole('alert')).textContent
    ).toBe('Estudante não encontrado.')
  })

  it('pede para verificar o backend quando o servidor está desligado', async () => {
    getStudent.mockRejectedValue(
      new ApiError(
        0,
        'Não foi possível contactar o servidor.'
      )
    )

    renderAt('/students/4')

    expect(
      (await screen.findByRole('alert')).textContent
    ).toContain('Verifique se o backend')
  })

  it('mostra a mensagem de sucesso que vem da página de criar ou editar', async () => {
    getStudent.mockResolvedValue({
      id: 4,
      number: '100',
      name: 'Ana Silva',
      email: 'ana@isep.ipp.pt',
      course: 'LEI',
      curricularYear: 2,
    })

    render(
      <MemoryRouter initialEntries={[{ pathname: '/students/4', state: { success: 'Alterações guardadas.' } }]}>
        <Routes>
          <Route path="/students/:id" element={<StudentDetailPage />} />
        </Routes>
      </MemoryRouter>,
    )

    // o texto de sucesso é uma zona de estado, lida pelo leitor de ecrã
    const message = await screen.findByText('Alterações guardadas.')
    expect(message.getAttribute('role')).toBe('status')
  })
})
