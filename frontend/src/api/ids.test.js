import { afterEach, describe, expect, it, vi } from 'vitest'
import { AcademicRecordApiError, listAcademicRecords } from './academicRecords'
import { ApiError, getStudent, getStudentProfile, updateStudent } from './students'

afterEach(() => {
  vi.unstubAllGlobals()
})

function stubFetch() {
  const fetchMock = vi.fn().mockResolvedValue({ ok: true, status: 200, json: async () => ({}) })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

describe('ids nos endereços da api', () => {
  it('aceita o id como número ou como texto numérico', async () => {
    const fetchMock = stubFetch()

    await getStudent('4')
    await getStudent(4)

    expect(fetchMock).toHaveBeenNthCalledWith(1, '/api/students/4', undefined)
    expect(fetchMock).toHaveBeenNthCalledWith(2, '/api/students/4', undefined)
  })

  it('recusa um id que não seja um número inteiro positivo, sem chamar o servidor', () => {
    const fetchMock = stubFetch()

    for (const id of ['abc', '../admin', '4/profile', '1.5', '0', '-3', '', undefined]) {
      expect(() => getStudent(id)).toThrow(ApiError)
      expect(() => getStudentProfile(id)).toThrow('Estudante não encontrado.')
      expect(() => updateStudent(id, {})).toThrow(ApiError)
    }

    expect(fetchMock).not.toHaveBeenCalled()
  })

  it('o mesmo vale para os resultados académicos', async () => {
    const fetchMock = stubFetch()

    await listAcademicRecords('7')
    expect(fetchMock).toHaveBeenCalledWith('/api/students/7/records', undefined)

    expect(() => listAcademicRecords('../x')).toThrow(AcademicRecordApiError)
    expect(fetchMock).toHaveBeenCalledTimes(1)
  })
})
