import { describe, expect, it } from 'vitest'
import { competencyLabel, formatClock, formatDuration, formatScore, isCompetency } from './constants'

describe('constantes dos testes de nível', () => {
  it('só aceita as quatro competências do backend', () => {
    expect(isCompetency('PROGRAMMING')).toBe(true)
    expect(isCompetency('SOFTWARE_ENGINEERING')).toBe(true)
    expect(isCompetency('programming')).toBe(false)
    expect(isCompetency('SOCIOLOGY')).toBe(false)
    expect(isCompetency(undefined)).toBe(false)
  })

  it('dá o nome em português da competência', () => {
    expect(competencyLabel('DATABASES')).toBe('Bases de dados')
    expect(competencyLabel('OUTRA')).toBe('OUTRA')
  })

  it('escreve a duração por extenso', () => {
    expect(formatDuration(45)).toBe('45 s')
    expect(formatDuration(60)).toBe('1 min')
    expect(formatDuration(90)).toBe('1 min 30 s')
    expect(formatDuration(600)).toBe('10 min')
  })

  it('escreve o relógio do cronómetro', () => {
    expect(formatClock(0)).toBe('00:00')
    expect(formatClock(83)).toBe('01:23')
    expect(formatClock(600)).toBe('10:00')
  })

  it('escreve a nota com duas casas decimais', () => {
    expect(formatScore(15.4)).toBe('15.40 / 20')
    expect(formatScore(0)).toBe('0.00 / 20')
  })
})
