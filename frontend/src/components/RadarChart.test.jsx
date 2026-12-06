import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'
import RadarChart from './RadarChart'

afterEach(cleanup)

const AXES = [
  { key: 'A', label: 'Programação', value: 20 },
  { key: 'B', label: 'Matemática', value: 10 },
  { key: 'C', label: 'Bases de dados', value: null },
  { key: 'D', label: 'Engenharia de software', value: 5 },
]

describe('RadarChart', () => {
  it('descreve os valores para quem não vê o gráfico', () => {
    render(<RadarChart label="Perfil" axes={AXES} />)

    const description = screen.getByRole('img', { name: /Perfil/ }).getAttribute('aria-label')
    expect(description).toContain('Programação 20/20')
    expect(description).toContain('Matemática 10/20')
    expect(description).toContain('Bases de dados sem dados')
  })

  it('uma competência sem dados não tem ponto e diz "sem dados"', () => {
    const { container } = render(<RadarChart label="Perfil" axes={AXES} />)

    expect(container.querySelectorAll('.radar__dot')).toHaveLength(3)
    expect(screen.getByText('sem dados')).toBeTruthy()
  })

  it('o valor máximo chega à ponta do eixo e um valor acima do máximo não passa dela', () => {
    const axes = [
      { key: 'A', label: 'A', value: 25 },
      { key: 'B', label: 'B', value: 0 },
      { key: 'C', label: 'C', value: 0 },
    ]
    const { container } = render(<RadarChart label="Perfil" axes={axes} />)

    // o primeiro eixo aponta para cima: centro (160, 135) menos o raio (78)
    expect(container.querySelector('.radar__area').getAttribute('points').split(' ')[0]).toBe('160.0,57.0')
  })

  it('escreve o nome de cada eixo e parte os nomes compridos em linhas', () => {
    render(<RadarChart label="Perfil" axes={AXES} />)

    expect(screen.getByText('Programação')).toBeTruthy()
    expect(screen.getByText('Engenharia')).toBeTruthy()
    expect(screen.getByText('de software')).toBeTruthy()
  })

  it('não usa estilos inline (o servidor só aceita estilos de ficheiros)', () => {
    const { container } = render(<RadarChart label="Perfil" axes={AXES} />)

    expect(container.querySelector('[style]')).toBeNull()
  })
})
