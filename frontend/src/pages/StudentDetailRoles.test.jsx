import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { listAcademicRecords, listCourseUnits } from '../api/academicRecords'
import { getStudent, getStudentProfile } from '../api/students'
import { clearSession, saveSession } from '../auth/session'
import StudentDetailPage from './StudentDetailPage'

vi.mock('../api/students', async (importOriginal) => ({
  ...(await importOriginal()),
  getStudent: vi.fn(),
  getStudentProfile: vi.fn(),
}))

vi.mock('../api/academicRecords', () => ({
  listAcademicRecords: vi.fn(),
  listCourseUnits: vi.fn(),
  createAcademicRecord: vi.fn(),
}))

const STUDENT = { id: 2, username: 'ana', role: 'ESTUDANTE', studentId: 4 }
const TEACHER = { id: 4, username: 'rui', role: 'DOCENTE', studentId: null }
const SERVICES = { id: 1, username: 'admin', role: 'SERVICOS_ACADEMICOS', studentId: null }

afterEach(() => {
  cleanup()
  clearSession()
})

// abre o detalhe do estudante 4 como o utilizador indicado
async function openAs(user) {
  saveSession({ token: 'abc', user })
  render(
    <MemoryRouter initialEntries={['/students/4']}>
      <Routes>
        <Route path="/students/:id" element={<StudentDetailPage />} />
      </Routes>
    </MemoryRouter>
  )
  await screen.findByRole('heading', { name: 'Ana' })
}

// o que está visível no ecrã, para comparar por papel
function visible() {
  return {
    editar: screen.queryByRole('link', { name: 'Editar' }) !== null,
    voltar: screen.queryByRole('link', { name: 'Voltar à lista' }) !== null,
    registarNota: screen.queryByRole('heading', { name: 'Registar novo resultado' }) !== null,
    historico: screen.queryByRole('heading', { name: 'Histórico académico' }) !== null,
    perfil: screen.queryByRole('heading', { name: 'Perfil' }) !== null,
  }
}

describe('controlos do detalhe do estudante por papel', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    getStudent.mockResolvedValue({ id: 4, number: '100', name: 'Ana', curricularYear: 1 })
    getStudentProfile.mockReturnValue(new Promise(() => {}))
    listAcademicRecords.mockResolvedValue([])
    listCourseUnits.mockResolvedValue([])
  })

  it('o próprio estudante só pode ver os dados, o histórico e o perfil', async () => {
    await openAs(STUDENT)

    expect(visible()).toEqual({
      editar: false,
      voltar: false,
      registarNota: false,
      historico: true,
      perfil: true,
    })
  })

  it('os Serviços Académicos editam e registam notas', async () => {
    await openAs(SERVICES)

    // espera o histórico carregar, que é quando o formulário aparece
    expect(await screen.findByRole('heading', { name: 'Registar novo resultado' })).toBeTruthy()
    expect(visible()).toEqual({
      editar: true,
      voltar: true,
      registarNota: true,
      historico: true,
      perfil: true,
    })
  })

  it('o docente só vê: sem editar e sem registar notas', async () => {
    await openAs(TEACHER)

    expect(visible()).toEqual({
      editar: false,
      voltar: true,
      registarNota: false,
      historico: true,
      perfil: true,
    })
  })
})
