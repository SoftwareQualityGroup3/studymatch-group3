import { cleanup, render, screen, waitFor, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import LevelTestsSection from './LevelTestsSection'
import { ApiError } from '../api/students'
import { listTests } from '../api/levelTests'

vi.mock('../api/levelTests', () => ({
  listTests: vi.fn(),
}))

beforeEach(() => {
  listTests.mockReset()
})

afterEach(() => {
  cleanup()
})

function renderSection(studentId = 4) {
  return render(
    <MemoryRouter>
      <LevelTestsSection studentId={studentId} />
    </MemoryRouter>
  )
}

function card(label) {
  return screen.getByRole('article', { name: `Teste de ${label}` })
}

describe('LevelTestsSection', () => {
  it('mostra um cartão por competência, pela ordem do ecrã', async () => {
    listTests.mockResolvedValue([])

    renderSection()

    await screen.findByText('Ainda não fez nenhum teste de nível.')
    const titles = screen.getAllByRole('heading', { level: 4 }).map((heading) => heading.textContent)
    expect(titles).toEqual(['Programação', 'Matemática', 'Bases de dados', 'Engenharia de software'])
    expect(listTests).toHaveBeenCalledWith(4)
  })

  it('mostra "A carregar..." enquanto espera pela resposta', () => {
    listTests.mockReturnValue(new Promise(() => {}))

    renderSection()

    expect(screen.getByText('A carregar...')).toBeTruthy()
    expect(screen.queryByRole('article')).toBeNull()
  })

  it('um teste sem sessão está por fazer e convida a começar', async () => {
    listTests.mockResolvedValue([])

    renderSection()

    await screen.findByText('Ainda não fez nenhum teste de nível.')
    const databases = card('Bases de dados')
    expect(within(databases).getByText('Estado: Por fazer')).toBeTruthy()
    const link = within(databases).getByRole('link', { name: 'Começar teste de Bases de dados' })
    expect(link.getAttribute('href')).toBe('/students/4/tests/DATABASES')
  })

  it('um teste em curso convida a continuar', async () => {
    listTests.mockResolvedValue([
      { competency: 'MATHEMATICS', status: 'IN_PROGRESS', startedAt: '2026-12-05T10:00:00', finishedAt: null, score: 0 },
    ])

    renderSection()

    const maths = await waitFor(() => card('Matemática'))
    await within(maths).findByText('Estado: Em curso')
    expect(within(maths).getByRole('link', { name: 'Continuar teste de Matemática' }).getAttribute('href')).toBe(
      '/students/4/tests/MATHEMATICS'
    )
    expect(within(maths).queryByText(/Resultado/)).toBeNull()
  })

  it('um teste terminado mostra o resultado e já não tem ligação', async () => {
    listTests.mockResolvedValue([
      {
        competency: 'PROGRAMMING',
        status: 'FINISHED',
        startedAt: '2026-12-05T10:00:00',
        finishedAt: '2026-12-05T10:30:00',
        score: 15.4,
      },
    ])

    renderSection()

    const programming = await waitFor(() => card('Programação'))
    await within(programming).findByText('Estado: Terminado')
    expect(within(programming).getByText('Resultado: 15.40 / 20')).toBeTruthy()
    expect(within(programming).queryByRole('link')).toBeNull()
    // as outras competências continuam por fazer
    expect(within(card('Matemática')).getByText('Estado: Por fazer')).toBeTruthy()
    expect(screen.queryByText('Ainda não fez nenhum teste de nível.')).toBeNull()
  })

  it('um resultado de zero também aparece', async () => {
    listTests.mockResolvedValue([
      { competency: 'DATABASES', status: 'FINISHED', startedAt: null, finishedAt: null, score: 0 },
    ])

    renderSection()

    expect(await screen.findByText('Resultado: 0.00 / 20')).toBeTruthy()
  })

  it('mostra um erro quando o backend não responde', async () => {
    listTests.mockRejectedValue(new ApiError(0, 'Não foi possível contactar o servidor.'))

    renderSection()

    const alert = await screen.findByRole('alert')
    expect(alert.textContent).toContain('Não foi possível carregar os testes de nível')
    expect(screen.queryByRole('article')).toBeNull()
  })

  it('explica o 403 quando não é o próprio estudante', async () => {
    listTests.mockRejectedValue(new ApiError(403, 'Access denied'))

    renderSection()

    const alert = await screen.findByRole('alert')
    expect(alert.textContent).toBe('Só o próprio estudante vê os seus testes de nível.')
  })

  it('nunca mostra os testes de outro estudante ao mudar de estudante', async () => {
    listTests.mockResolvedValueOnce([
      { competency: 'PROGRAMMING', status: 'FINISHED', startedAt: null, finishedAt: null, score: 10 },
    ])
    const { rerender } = renderSection(4)
    await screen.findByText('Resultado: 10.00 / 20')

    listTests.mockReturnValueOnce(new Promise(() => {}))
    rerender(
      <MemoryRouter>
        <LevelTestsSection studentId={5} />
      </MemoryRouter>
    )

    expect(screen.getByText('A carregar...')).toBeTruthy()
    expect(screen.queryByText('Resultado: 10.00 / 20')).toBeNull()
  })
})
