import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { Link, MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, describe, expect, it } from 'vitest'
import RouteAnnouncer, { MAIN_ID } from './RouteAnnouncer'

afterEach(() => {
  cleanup()
  document.title = ''
})

function renderApp(startAt = '/students') {
  return render(
    <MemoryRouter initialEntries={[startAt]}>
      <RouteAnnouncer />
      <Link to="/contexts">ir para contextos</Link>
      <main id={MAIN_ID} tabIndex={-1}>
        <Routes>
          <Route path="*" element={<p>conteúdo</p>} />
        </Routes>
      </main>
    </MemoryRouter>
  )
}

describe('RouteAnnouncer', () => {
  it('põe o título da página no separador', () => {
    renderApp('/students')

    expect(document.title).toBe('Estudantes · StudyMatch')
  })

  it('não anuncia nada na primeira abertura', () => {
    const { container } = renderApp('/students')

    expect(container.querySelector('[aria-live="polite"]').textContent).toBe('')
  })

  it('ao mudar de página muda o título, anuncia o nome e passa o foco para o conteúdo', () => {
    const { container } = renderApp('/students')

    fireEvent.click(screen.getByText('ir para contextos'))

    expect(document.title).toBe('Contextos · StudyMatch')
    expect(container.querySelector('[aria-live="polite"]').textContent).toBe('Contextos')
    expect(document.activeElement).toBe(document.getElementById(MAIN_ID))
  })
})
