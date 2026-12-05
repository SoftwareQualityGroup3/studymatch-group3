import { describe, expect, it } from 'vitest'
import { canTakeTests } from './permissions'

const STUDENT = { id: 9, username: 'ana', role: 'ESTUDANTE', studentId: 4 }

describe('canTakeTests', () => {
  it('o estudante faz os seus próprios testes', () => {
    expect(canTakeTests(STUDENT, 4)).toBe(true)
    // o id vem do endereço da página, por isso pode ser texto
    expect(canTakeTests(STUDENT, '4')).toBe(true)
  })

  it('o estudante não faz os testes de outro estudante', () => {
    expect(canTakeTests(STUDENT, 5)).toBe(false)
  })

  it('os outros perfis não fazem testes de nível', () => {
    expect(canTakeTests({ ...STUDENT, role: 'DOCENTE', studentId: null }, 4)).toBe(false)
    expect(canTakeTests({ ...STUDENT, role: 'SERVICOS_ACADEMICOS', studentId: null }, 4)).toBe(false)
  })

  it('sem sessão não faz testes', () => {
    expect(canTakeTests(null, 4)).toBe(false)
    expect(canTakeTests(undefined, 4)).toBe(false)
  })

  it('um estudante sem ficha associada não faz testes', () => {
    expect(canTakeTests({ ...STUDENT, studentId: null }, 4)).toBe(false)
  })
})
