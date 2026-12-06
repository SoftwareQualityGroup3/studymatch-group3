import { act, cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import LevelTestPage from './LevelTestPage'
import { ApiError } from '../api/students'
import { answerItem, getTest, startTest, submitCode } from '../api/levelTests'

vi.mock('../api/levelTests', () => ({
  getTest: vi.fn(),
  startTest: vi.fn(),
  answerItem: vi.fn(),
  submitCode: vi.fn(),
}))

// o servidor ainda não tem sessão deste teste
const NO_SESSION = new ApiError(404, 'Sem sessão', { competency: 'Ainda não começou este teste' })

// prazo daqui a 90 segundos, como o backend faria para um item de Matemática
const DEADLINE = '2026-12-05T10:01:30Z'
const NOW = new Date('2026-12-05T10:00:00Z')

function choiceItem(position, overrides = {}) {
  return {
    position,
    totalItems: 20,
    statement: `Enunciado ${position}`,
    options: [
      { id: 'A', text: 'primeira' },
      { id: 'B', text: 'segunda' },
      { id: 'C', text: 'terceira' },
      { id: 'D', text: 'quarta' },
    ],
    timeLimitSeconds: 90,
    deadline: DEADLINE,
    programming: null,
    ...overrides,
  }
}

function programmingItem(position) {
  return {
    position,
    totalItems: 4,
    statement: 'Soma dois inteiros.\nDevolve a soma.',
    options: [],
    timeLimitSeconds: 600,
    deadline: '2026-12-05T10:10:00Z',
    programming: {
      signature: 'int soma(int a, int b)',
      examples: [
        { input: '1, 2', output: '3' },
        { input: '0, 0', output: '0' },
      ],
    },
  }
}

function session(competency, currentItem, overrides = {}) {
  return { sessionId: 7, competency, status: 'IN_PROGRESS', currentItem, score: 0, ...overrides }
}

function finishedSession(competency, score) {
  return { sessionId: 7, competency, status: 'FINISHED', currentItem: null, score }
}

function renderAt(competency, studentId = 4) {
  return render(
    <MemoryRouter initialEntries={[`/students/${studentId}/tests/${competency}`]}>
      <Routes>
        <Route path="/students/:id/tests/:competency" element={<LevelTestPage />} />
        <Route path="/students/:id" element={<p>perfil do estudante</p>} />
      </Routes>
    </MemoryRouter>
  )
}

// deixa passar as promessas pendentes (e os temporizadores falsos) sem esperar tempo real
async function flush() {
  await act(async () => {
    await vi.advanceTimersByTimeAsync(0)
  })
}

async function advance(ms) {
  await act(async () => {
    await vi.advanceTimersByTimeAsync(ms)
  })
}

beforeEach(() => {
  vi.useFakeTimers()
  vi.setSystemTime(NOW)
  getTest.mockReset()
  startTest.mockReset()
  answerItem.mockReset()
  submitCode.mockReset()
})

afterEach(() => {
  cleanup()
  vi.useRealTimers()
})

describe('LevelTestPage: aviso inicial', () => {
  it('avisa do tempo e de que não se pode voltar atrás', async () => {
    getTest.mockRejectedValue(NO_SESSION)

    renderAt('DATABASES')
    await flush()

    expect(screen.getByRole('heading', { name: 'Teste de nível: Bases de dados' })).toBeTruthy()
    expect(screen.getByText(/20 perguntas/)).toBeTruthy()
    expect(screen.getByText(/tempo limite de 1 min/)).toBeTruthy()
    expect(screen.getByText(/Não pode voltar atrás/)).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Começar o teste' })).toBeTruthy()
    expect(screen.queryByText('Resolva no papel.')).toBeNull()
    expect(startTest).not.toHaveBeenCalled()
  })

  it('em Matemática lembra que se resolve no papel', async () => {
    getTest.mockRejectedValue(NO_SESSION)

    renderAt('MATHEMATICS')
    await flush()

    expect(screen.getByText('Resolva no papel.')).toBeTruthy()
    expect(screen.getByText(/1 min 30 s/)).toBeTruthy()
  })

  it('em Programação fala em problemas e no tempo de cada um', async () => {
    getTest.mockRejectedValue(NO_SESSION)

    renderAt('PROGRAMMING')
    await flush()

    expect(screen.getByText(/4 problemas/)).toBeTruthy()
    expect(screen.getByText(/10 min/)).toBeTruthy()
  })

  it('mostra "A carregar..." enquanto pergunta ao servidor', () => {
    getTest.mockReturnValue(new Promise(() => {}))

    renderAt('DATABASES')

    expect(screen.getByText('A carregar...')).toBeTruthy()
  })

  it('só começa o teste ao carregar no botão', async () => {
    getTest.mockRejectedValue(NO_SESSION)
    startTest.mockResolvedValue(session('DATABASES', choiceItem(1)))

    renderAt('DATABASES')
    await flush()
    fireEvent.click(screen.getByRole('button', { name: 'Começar o teste' }))
    await flush()

    expect(startTest).toHaveBeenCalledWith('4', 'DATABASES')
    expect(screen.getByText('Enunciado 1')).toBeTruthy()
    expect(screen.getByText('Pergunta 1 / 20')).toBeTruthy()
  })

  it('a ligação do aviso volta ao perfil', async () => {
    getTest.mockRejectedValue(NO_SESSION)

    renderAt('DATABASES')
    await flush()

    expect(screen.getByRole('link', { name: 'Voltar ao perfil' }).getAttribute('href')).toBe('/students/4')
  })
})

describe('LevelTestPage: pergunta de escolha', () => {
  async function openQuestion(position = 7, competency = 'MATHEMATICS') {
    getTest.mockResolvedValue(session(competency, choiceItem(position)))
    renderAt(competency)
    await flush()
  }

  it('retoma a sessão em curso sem passar pelo aviso inicial', async () => {
    await openQuestion(7)

    expect(startTest).not.toHaveBeenCalled()
    expect(screen.queryByRole('button', { name: 'Começar o teste' })).toBeNull()
    expect(screen.getByText('Enunciado 7')).toBeTruthy()
  })

  it('mostra o progresso e as opções com "Não sei"', async () => {
    await openQuestion(7)

    expect(screen.getByText('Pergunta 7 / 20')).toBeTruthy()
    const progress = screen.getByRole('progressbar', { name: 'Progresso do teste' })
    expect(progress.getAttribute('max')).toBe('20')
    expect(progress.getAttribute('value')).toBe('7')

    const labels = screen.getAllByRole('radio').map((radio) => radio.closest('label').textContent.trim())
    expect(labels).toEqual(['A. primeira', 'B. segunda', 'C. terceira', 'D. quarta', 'Não sei'])
  })

  it('mostra o cronómetro e vai descontando os segundos', async () => {
    await openQuestion()

    expect(screen.getByRole('timer').textContent).toContain('01:30')

    await advance(5000)

    expect(screen.getByRole('timer').textContent).toContain('01:25')
  })

  it('avisa o leitor de ecrã só quando faltam 60, 30 e 10 segundos e quando o tempo acaba', async () => {
    await openQuestion()
    const live = () => document.querySelector('[aria-live="polite"]').textContent

    // com 90 segundos ainda não diz nada
    expect(live()).toBe('')

    await advance(30_000)
    expect(live()).toBe('Restam 60 segundos.')

    await advance(30_000)
    expect(live()).toBe('Restam 30 segundos.')

    await advance(20_000)
    expect(live()).toBe('Restam 10 segundos.')

    await advance(10_000)
    expect(live()).toBe('Tempo esgotado.')
  })

  it('o cronómetro em si não é lido a cada segundo', async () => {
    await openQuestion()

    expect(screen.getByRole('timer').closest('[aria-live="polite"]')).toBeNull()
  })

  it('não tem botão nem ligação para voltar atrás durante o teste', async () => {
    await openQuestion()

    expect(screen.queryByRole('link')).toBeNull()
    expect(screen.queryByRole('button', { name: /voltar|anterior/i })).toBeNull()
  })

  it('em Matemática mostra "Resolva no papel." também durante o teste', async () => {
    await openQuestion(1, 'MATHEMATICS')

    expect(screen.getByText('Resolva no papel.')).toBeTruthy()
  })

  it('nas outras competências não mostra "Resolva no papel."', async () => {
    await openQuestion(1, 'DATABASES')

    expect(screen.queryByText('Resolva no papel.')).toBeNull()
  })

  it('"Responder" só fica ativo depois de escolher uma opção', async () => {
    await openQuestion()
    const button = screen.getByRole('button', { name: 'Responder' })

    expect(button.disabled).toBe(true)

    fireEvent.click(screen.getByLabelText('B. segunda'))

    expect(button.disabled).toBe(false)
    expect(answerItem).not.toHaveBeenCalled()
  })

  it('envia a resposta e passa à pergunta seguinte', async () => {
    await openQuestion(7)
    answerItem.mockResolvedValue(session('MATHEMATICS', choiceItem(8)))

    fireEvent.click(screen.getByLabelText('C. terceira'))
    fireEvent.click(screen.getByRole('button', { name: 'Responder' }))
    await flush()

    expect(answerItem).toHaveBeenCalledWith('4', 'MATHEMATICS', 7, 'C')
    expect(screen.getByText('Enunciado 8')).toBeTruthy()
    expect(screen.getByText('Pergunta 8 / 20')).toBeTruthy()
    // a nova pergunta começa sem nada escolhido
    expect(screen.getAllByRole('radio').every((radio) => !radio.checked)).toBe(true)
  })

  it('"Não sei" envia DONT_KNOW', async () => {
    await openQuestion(7)
    answerItem.mockResolvedValue(session('MATHEMATICS', choiceItem(8)))

    fireEvent.click(screen.getByLabelText('Não sei'))
    fireEvent.click(screen.getByRole('button', { name: 'Responder' }))
    await flush()

    expect(answerItem).toHaveBeenCalledWith('4', 'MATHEMATICS', 7, 'DONT_KNOW')
  })

  it('a última resposta mostra o resultado do teste', async () => {
    await openQuestion(20)
    answerItem.mockResolvedValue(finishedSession('MATHEMATICS', 13.5))

    fireEvent.click(screen.getByLabelText('A. primeira'))
    fireEvent.click(screen.getByRole('button', { name: 'Responder' }))
    await flush()

    expect(screen.getByText('Teste terminado.')).toBeTruthy()
    expect(screen.getByText('Resultado: 13.50 / 20')).toBeTruthy()
    expect(screen.queryByRole('timer')).toBeNull()
    expect(screen.getByRole('link', { name: 'Voltar ao perfil' }).getAttribute('href')).toBe('/students/4')
  })

  it('um teste já terminado abre direto no resultado', async () => {
    getTest.mockResolvedValue(finishedSession('DATABASES', 8))

    renderAt('DATABASES')
    await flush()

    expect(screen.getByText('Resultado: 8.00 / 20')).toBeTruthy()
    expect(screen.queryByRole('button', { name: 'Começar o teste' })).toBeNull()
  })

  it('um resultado de zero também aparece', async () => {
    getTest.mockResolvedValue(finishedSession('DATABASES', 0))

    renderAt('DATABASES')
    await flush()

    expect(screen.getByText('Resultado: 0.00 / 20')).toBeTruthy()
  })

  it('o enunciado entra como texto e nunca como html', async () => {
    getTest.mockResolvedValue(
      session('DATABASES', choiceItem(1, { statement: '<img src=x onerror=alert(1)>' }))
    )

    const { container } = renderAt('DATABASES')
    await flush()

    expect(container.querySelector('img')).toBeNull()
    expect(screen.getByText('<img src=x onerror=alert(1)>')).toBeTruthy()
  })
})

describe('LevelTestPage: fim do tempo', () => {
  it('quando o tempo acaba bloqueia a pergunta e pede ao servidor o estado', async () => {
    getTest.mockResolvedValue(session('MATHEMATICS', choiceItem(7)))
    renderAt('MATHEMATICS')
    await flush()
    getTest.mockClear()

    await advance(90_000)

    expect(screen.getByRole('timer').textContent).toContain('00:00')
    expect(screen.getByRole('timer').textContent).toContain('tempo esgotado')
    expect(screen.getByRole('button', { name: 'Responder' }).disabled).toBe(true)
    // as opções estão num fieldset desativado
    expect(screen.getAllByRole('radio').every((radio) => radio.matches(':disabled'))).toBe(true)
    // ainda não perguntou: espera um pouco pela tolerância do servidor
    expect(getTest).not.toHaveBeenCalled()

    // continua sem perguntar durante a tolerância do servidor
    await advance(2000)
    expect(getTest).not.toHaveBeenCalled()

    getTest.mockResolvedValue(session('MATHEMATICS', choiceItem(8, { deadline: '2026-12-05T10:03:00Z' })))
    await advance(1000)

    expect(getTest).toHaveBeenCalledTimes(1)
    expect(screen.getByText('Enunciado 8')).toBeTruthy()
    expect(screen.getByRole('timer').textContent).not.toContain('tempo esgotado')
  })

  it('se o servidor ainda mostra o mesmo item, tenta outra vez', async () => {
    getTest.mockResolvedValue(session('MATHEMATICS', choiceItem(7)))
    renderAt('MATHEMATICS')
    await flush()
    getTest.mockClear()

    await advance(90_000)
    await advance(3000)
    await advance(3000)

    expect(getTest.mock.calls.length).toBeGreaterThanOrEqual(2)
  })

  it('o último item sem resposta leva ao resultado', async () => {
    getTest.mockResolvedValue(session('MATHEMATICS', choiceItem(20)))
    renderAt('MATHEMATICS')
    await flush()

    await advance(90_000)
    getTest.mockResolvedValue(finishedSession('MATHEMATICS', 11))
    await advance(3000)

    expect(screen.getByText('Resultado: 11.00 / 20')).toBeTruthy()
  })
})

describe('LevelTestPage: Programação', () => {
  async function openProblem(position = 1) {
    getTest.mockResolvedValue(session('PROGRAMMING', programmingItem(position)))
    renderAt('PROGRAMMING')
    await flush()
  }

  it('mostra enunciado, assinatura, exemplos e um editor simples', async () => {
    await openProblem(2)

    expect(screen.getByText('Problema 2 / 4')).toBeTruthy()
    expect(screen.getByText('Soma dois inteiros.')).toBeTruthy()
    expect(screen.getByText('Devolve a soma.')).toBeTruthy()
    expect(screen.getByText('int soma(int a, int b)')).toBeTruthy()
    expect(screen.getByRole('heading', { name: 'Exemplos', level: 3 })).toBeTruthy()
    expect(screen.getAllByRole('listitem')).toHaveLength(2)
    const editor = screen.getByLabelText('O seu código')
    expect(editor.tagName).toBe('TEXTAREA')
    expect(screen.getByRole('timer').textContent).toContain('10:00')
  })

  it('não tem botão de correr exemplos nem mostra testes escondidos', async () => {
    await openProblem()

    expect(screen.queryByRole('button', { name: /correr/i })).toBeNull()
  })

  it('"Submeter" só fica ativo com código escrito', async () => {
    await openProblem()
    const submit = screen.getByRole('button', { name: 'Submeter' })

    expect(submit.disabled).toBe(true)

    fireEvent.change(screen.getByLabelText('O seu código'), { target: { value: '   ' } })
    expect(submit.disabled).toBe(true)

    fireEvent.change(screen.getByLabelText('O seu código'), { target: { value: 'return a + b;' } })
    expect(submit.disabled).toBe(false)
  })

  it('submete o código e mostra o resultado antes de passar ao seguinte', async () => {
    await openProblem(1)
    submitCode.mockResolvedValue({
      passedTests: 3,
      totalTests: 5,
      compilationError: null,
      expired: false,
      session: session('PROGRAMMING', programmingItem(2)),
    })

    fireEvent.change(screen.getByLabelText('O seu código'), { target: { value: 'return a + b;' } })
    fireEvent.click(screen.getByRole('button', { name: 'Submeter' }))
    await flush()

    expect(submitCode).toHaveBeenCalledWith('4', 1, 'return a + b;')
    expect(screen.getByText('Passou 3 de 5 testes.')).toBeTruthy()
    // o editor sai e não se pode submeter outra vez o mesmo problema
    expect(screen.queryByLabelText('O seu código')).toBeNull()
    expect(screen.queryByRole('button', { name: 'Submeter' })).toBeNull()
    expect(screen.queryByRole('timer')).toBeNull()

    fireEvent.click(screen.getByRole('button', { name: 'Continuar' }))

    expect(screen.getByText('Problema 2 / 4')).toBeTruthy()
    expect((screen.getByLabelText('O seu código')).value).toBe('')
  })

  it('mostra o erro de compilação', async () => {
    await openProblem(1)
    submitCode.mockResolvedValue({
      passedTests: 0,
      totalTests: 5,
      compilationError: "';' expected",
      expired: false,
      session: session('PROGRAMMING', programmingItem(2)),
    })

    fireEvent.change(screen.getByLabelText('O seu código'), { target: { value: 'return a + b' } })
    fireEvent.click(screen.getByRole('button', { name: 'Submeter' }))
    await flush()

    expect(screen.getByText('O código não compilou:')).toBeTruthy()
    expect(screen.getByText("';' expected")).toBeTruthy()
  })

  it('avisa quando o tempo acabou antes de o código chegar', async () => {
    await openProblem(1)
    submitCode.mockResolvedValue({
      passedTests: 0,
      totalTests: 0,
      compilationError: null,
      expired: true,
      session: session('PROGRAMMING', programmingItem(2)),
    })

    fireEvent.change(screen.getByLabelText('O seu código'), { target: { value: 'x' } })
    fireEvent.click(screen.getByRole('button', { name: 'Submeter' }))
    await flush()

    expect(screen.getByText('O tempo acabou antes de o código chegar: não foi avaliado.')).toBeTruthy()
    expect(screen.queryByText(/Passou/)).toBeNull()
  })

  it('a última submissão leva a "Ver resultado"', async () => {
    await openProblem(4)
    submitCode.mockResolvedValue({
      passedTests: 5,
      totalTests: 5,
      compilationError: null,
      expired: false,
      session: finishedSession('PROGRAMMING', 12.5),
    })

    fireEvent.change(screen.getByLabelText('O seu código'), { target: { value: 'x' } })
    fireEvent.click(screen.getByRole('button', { name: 'Submeter' }))
    await flush()
    fireEvent.click(screen.getByRole('button', { name: 'Ver resultado' }))

    expect(screen.getByText('Teste terminado.')).toBeTruthy()
    expect(screen.getByText('Resultado: 12.50 / 20')).toBeTruthy()
  })

  it('"Não sei" envia DONT_KNOW sem código', async () => {
    await openProblem(1)
    answerItem.mockResolvedValue(session('PROGRAMMING', programmingItem(2)))

    fireEvent.click(screen.getByRole('button', { name: 'Não sei' }))
    await flush()

    expect(answerItem).toHaveBeenCalledWith('4', 'PROGRAMMING', 1, 'DONT_KNOW')
    expect(submitCode).not.toHaveBeenCalled()
    expect(screen.getByText('Problema 2 / 4')).toBeTruthy()
  })

  it('não mostra "Resolva no papel."', async () => {
    await openProblem()

    expect(screen.queryByText('Resolva no papel.')).toBeNull()
  })
})

describe('LevelTestPage: erros', () => {
  it('uma competência desconhecida mostra "Teste não encontrado." sem pedir nada', async () => {
    renderAt('SOCIOLOGY')
    await flush()

    expect(screen.getByRole('alert').textContent).toBe('Teste não encontrado.')
    expect(getTest).not.toHaveBeenCalled()
  })

  it('um estudante inexistente mostra o erro e a ligação ao perfil', async () => {
    getTest.mockRejectedValue(new ApiError(404, 'Não existe', { id: 'Estudante não encontrado' }))

    renderAt('DATABASES')
    await flush()

    expect(screen.getByRole('alert').textContent).toBe('Estudante não encontrado.')
    expect(screen.getByRole('link', { name: 'Voltar ao perfil' })).toBeTruthy()
  })

  it('um 403 ao abrir explica que só o próprio estudante faz o teste', async () => {
    getTest.mockRejectedValue(new ApiError(403, 'Access denied'))

    renderAt('DATABASES')
    await flush()

    expect(screen.getByRole('alert').textContent).toBe('Só o próprio estudante pode fazer os seus testes de nível.')
  })

  it('sem servidor mostra a mensagem de ligação', async () => {
    getTest.mockRejectedValue(new ApiError(0, 'Não foi possível contactar o servidor.'))

    renderAt('DATABASES')
    await flush()

    expect(screen.getByRole('alert').textContent).toBe('Não foi possível contactar o servidor.')
  })

  it('um 503 ao começar diz que o teste não está disponível e mantém o aviso', async () => {
    getTest.mockRejectedValue(NO_SESSION)
    startTest.mockRejectedValue(new ApiError(503, 'Indisponível'))

    renderAt('DATABASES')
    await flush()
    fireEvent.click(screen.getByRole('button', { name: 'Começar o teste' }))
    await flush()

    expect(screen.getByRole('alert').textContent).toBe('Este teste não está disponível neste momento. Tente mais tarde.')
    expect(screen.getByRole('button', { name: 'Começar o teste' }).disabled).toBe(false)
  })

  it('um erro ao responder mantém a pergunta no ecrã', async () => {
    getTest.mockResolvedValue(session('DATABASES', choiceItem(3)))
    answerItem.mockRejectedValue(new ApiError(0, 'Sem rede'))
    renderAt('DATABASES')
    await flush()

    fireEvent.click(screen.getByLabelText('A. primeira'))
    fireEvent.click(screen.getByRole('button', { name: 'Responder' }))
    await flush()

    expect(screen.getByRole('alert').textContent).toBe('Não foi possível contactar o servidor.')
    expect(screen.getByText('Enunciado 3')).toBeTruthy()
    // a escolha mantém-se para tentar outra vez
    expect(screen.getByLabelText('A. primeira').checked).toBe(true)
  })

  it('um 409 ao responder volta a pedir o estado verdadeiro ao servidor', async () => {
    getTest.mockResolvedValue(session('DATABASES', choiceItem(3)))
    renderAt('DATABASES')
    await flush()
    answerItem.mockRejectedValue(new ApiError(409, 'Item já não é o atual'))
    getTest.mockResolvedValue(session('DATABASES', choiceItem(4)))

    fireEvent.click(screen.getByLabelText('A. primeira'))
    fireEvent.click(screen.getByRole('button', { name: 'Responder' }))
    await flush()

    expect(screen.getByText('Enunciado 4')).toBeTruthy()
    expect(screen.queryByRole('alert')).toBeNull()
  })

  it('um 409 num teste que já terminou mostra o resultado', async () => {
    getTest.mockResolvedValue(session('DATABASES', choiceItem(3)))
    renderAt('DATABASES')
    await flush()
    answerItem.mockRejectedValue(new ApiError(409, 'Teste terminado'))
    getTest.mockResolvedValue(finishedSession('DATABASES', 9))

    fireEvent.click(screen.getByLabelText('A. primeira'))
    fireEvent.click(screen.getByRole('button', { name: 'Responder' }))
    await flush()

    expect(screen.getByText('Resultado: 9.00 / 20')).toBeTruthy()
  })

  it('um erro ao submeter código mantém o código escrito', async () => {
    getTest.mockResolvedValue(session('PROGRAMMING', programmingItem(1)))
    submitCode.mockRejectedValue(new ApiError(503, 'Indisponível'))
    renderAt('PROGRAMMING')
    await flush()

    fireEvent.change(screen.getByLabelText('O seu código'), { target: { value: 'return a + b;' } })
    fireEvent.click(screen.getByRole('button', { name: 'Submeter' }))
    await flush()

    expect(screen.getByRole('alert').textContent).toBe('Este teste não está disponível neste momento. Tente mais tarde.')
    expect(screen.getByLabelText('O seu código').value).toBe('return a + b;')
  })

  it('o botão fica inativo enquanto o pedido está a decorrer (sem respostas duplicadas)', async () => {
    getTest.mockResolvedValue(session('DATABASES', choiceItem(3)))
    answerItem.mockReturnValue(new Promise(() => {}))
    renderAt('DATABASES')
    await flush()

    fireEvent.click(screen.getByLabelText('A. primeira'))
    fireEvent.click(screen.getByRole('button', { name: 'Responder' }))
    await flush()
    fireEvent.click(screen.getByRole('button', { name: 'Responder' }))

    expect(answerItem).toHaveBeenCalledTimes(1)
    expect(screen.getByRole('button', { name: 'Responder' }).disabled).toBe(true)
  })

  it('uma resposta que chega depois de sair da página é ignorada', async () => {
    let resolveOld
    getTest.mockReturnValueOnce(new Promise((resolve) => (resolveOld = resolve)))
    const { unmount } = renderAt('DATABASES', 4)

    unmount()
    await act(async () => resolveOld(session('DATABASES', choiceItem(1))))

    expect(screen.queryByText('Enunciado 1')).toBeNull()
  })
})
