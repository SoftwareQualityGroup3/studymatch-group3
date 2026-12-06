import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import BusIndicator from './BusIndicator'
import GroupCard from './GroupCard'
import HelpMap from './HelpMap'
import SourceBadge from './SourceBadge'

const group = {
  number: 1,
  score: 72,
  scoreTerms: { troca: 10, resiliencia: 5, equilibrio: 2, repeticao: 0 },
  members: [
    {
      id: 1,
      name: 'Ana',
      profileSummary: [{ competency: 'PROGRAMMING', level: 15, source: 'TEST', confidence: 0.5 }],
    },
    { id: 2, name: 'Rui', profileSummary: [] },
  ],
  explanation: {
    helpMap: [{ helperName: 'Ana', helpedName: 'Rui', competency: 'PROGRAMMING', points: 3 }],
    resilience: [{ competency: 'PROGRAMMING', status: 'YELLOW', strongMembers: 1 }],
    reasons: ['Competências complementares'],
    welcomedStudents: [2],
  },
}

describe('componentes do design system', () => {
  it('o selo de origem mostra o texto da origem', () => {
    render(<SourceBadge source="MIXED" />)
    expect(screen.getByText('Notas e teste')).toBeTruthy()
  })

  it('o indicador de autocarro nunca mostra só a cor', () => {
    render(<BusIndicator status="RED" />)
    expect(screen.getByText(/Vermelho — nenhum membro forte/)).toBeTruthy()
  })

  it('o mapa de ajuda vazio diz que não há relações', () => {
    render(<HelpMap items={[]} />)
    expect(screen.getByText('Não há relações de ajuda identificadas.')).toBeTruthy()
  })

  it('o cartão de grupo mostra membros, termos de J, mapa de ajuda e resiliência', () => {
    render(<GroupCard group={group} />)

    expect(screen.getByRole('heading', { name: 'Grupo 1' })).toBeTruthy()
    expect(screen.getByText('Score: 72/100')).toBeTruthy()
    expect(screen.getByRole('img', { name: /Nível médio do grupo 1/ })).toBeTruthy()
    expect(screen.getByText('Ana')).toBeTruthy()
    expect(screen.getByText('Teste de nível')).toBeTruthy()
    expect(screen.getByText('Sem evidência de competências — acolhido neste grupo.')).toBeTruthy()
    expect(screen.getByText(/Ana → Rui · Programação · \+3/)).toBeTruthy()
    expect(screen.getByText(/Amarelo — 1 membro forte/)).toBeTruthy()
    expect(screen.getByText('Competências complementares')).toBeTruthy()
  })
})
