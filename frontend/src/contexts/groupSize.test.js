import { describe, expect, it } from 'vitest'
import { canFormGroups, groupSizeWarning } from './groupSize'

describe('canFormGroups', () => {
  it.each([0, 1, 2, 3, 6, 7, 11])('%i estudantes não dão grupos de 4 ou 5', (total) => {
    expect(canFormGroups(total)).toBe(false)
  })

  it.each([4, 5, 8, 9, 10, 12, 13, 14, 15, 23, 30])('%i estudantes dão grupos de 4 ou 5', (total) => {
    expect(canFormGroups(total)).toBe(true)
  })

  it('recusa valores que não são números inteiros', () => {
    expect(canFormGroups(4.5)).toBe(false)
    expect(canFormGroups(undefined)).toBe(false)
  })
})

describe('groupSizeWarning', () => {
  it('não avisa quando ainda não há ninguém selecionado', () => {
    expect(groupSizeWarning(0)).toBeNull()
  })

  it('não avisa quando o número serve', () => {
    expect(groupSizeWarning(8)).toBeNull()
  })

  it('avisa que faltam estudantes abaixo de 4', () => {
    expect(groupSizeWarning(1)).toContain('1 estudante não é possível')
    expect(groupSizeWarning(3)).toContain('pelo menos 4')
  })

  it.each([6, 7, 11])('avisa quando %i não se reparte em grupos de 4 ou 5', (total) => {
    expect(groupSizeWarning(total)).toContain(`${total} estudantes não é possível formar grupos de 4 ou 5`)
  })
})
