import { afterEach, describe, expect, it, vi } from 'vitest'
import { saveSession } from '../auth/session'
import { ApiError } from './students'
import { answerItem, getTest, listTests, startTest, submitCode } from './levelTests'

// cria uma resposta falsa do fetch com o estado e o corpo que quisermos
function mockResponse(status, body) {
  return {
    ok: status >= 200 && status < 300,
    status,
    json: async () => {
      if (body === undefined) throw new Error('sem corpo')
      return body
    },
  }
}

// apanha o erro lançado por uma chamada à api para o podermos inspecionar
async function catchError(promise) {
  try {
    await promise
  } catch (error) {
    return error
  }
  throw new Error('era esperado um erro e não houve nenhum')
}

afterEach(() => {
  vi.unstubAllGlobals()
  sessionStorage.clear()
})

describe('api dos testes de nível', () => {
  it('lista os testes do estudante com get /api/students/{id}/tests', async () => {
    const fetchMock = vi.fn().mockResolvedValue(mockResponse(200, [{ competency: 'PROGRAMMING' }]))
    vi.stubGlobal('fetch', fetchMock)

    const tests = await listTests(4)

    expect(fetchMock).toHaveBeenCalledWith('/api/students/4/tests', undefined)
    expect(tests).toEqual([{ competency: 'PROGRAMMING' }])
  })

  it('começa o teste com post /api/students/{id}/tests/{competência}', async () => {
    const fetchMock = vi.fn().mockResolvedValue(mockResponse(200, { sessionId: 1 }))
    vi.stubGlobal('fetch', fetchMock)

    const session = await startTest(4, 'MATHEMATICS')

    expect(fetchMock).toHaveBeenCalledWith('/api/students/4/tests/MATHEMATICS', { method: 'POST' })
    expect(session).toEqual({ sessionId: 1 })
  })

  it('lê a sessão com get /api/students/{id}/tests/{competência}', async () => {
    const fetchMock = vi.fn().mockResolvedValue(mockResponse(200, { sessionId: 1 }))
    vi.stubGlobal('fetch', fetchMock)

    await getTest(4, 'DATABASES')

    expect(fetchMock).toHaveBeenCalledWith('/api/students/4/tests/DATABASES', undefined)
  })

  it('responde ao item com put .../answer e o corpo em json', async () => {
    const fetchMock = vi.fn().mockResolvedValue(mockResponse(200, { sessionId: 1 }))
    vi.stubGlobal('fetch', fetchMock)

    await answerItem(4, 'SOFTWARE_ENGINEERING', 3, 'B')

    const [url, options] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/students/4/tests/SOFTWARE_ENGINEERING/answer')
    expect(options.method).toBe('PUT')
    expect(options.headers).toEqual({ 'Content-Type': 'application/json' })
    expect(JSON.parse(options.body)).toEqual({ position: 3, answer: 'B' })
  })

  it('envia o código com put .../PROGRAMMING/code', async () => {
    const fetchMock = vi.fn().mockResolvedValue(mockResponse(200, { passedTests: 2, totalTests: 5 }))
    vi.stubGlobal('fetch', fetchMock)

    const result = await submitCode(4, 2, 'int f() { return 1; }')

    const [url, options] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/students/4/tests/PROGRAMMING/code')
    expect(options.method).toBe('PUT')
    expect(JSON.parse(options.body)).toEqual({ position: 2, code: 'int f() { return 1; }' })
    expect(result).toEqual({ passedTests: 2, totalTests: 5 })
  })

  it('junta o cabeçalho de login quando há sessão', async () => {
    saveSession({ token: 'abc', user: { id: 1, username: 'ana', role: 'ESTUDANTE', studentId: 4 } })
    const fetchMock = vi.fn().mockResolvedValue(mockResponse(200, []))
    vi.stubGlobal('fetch', fetchMock)

    await listTests(4)

    expect(fetchMock.mock.calls[0][1].headers.Authorization).toBe('Basic abc')
  })

  it('não envia pedidos com um id de estudante inválido', async () => {
    const fetchMock = vi.fn()
    vi.stubGlobal('fetch', fetchMock)

    for (const id of ['abc', '0', '-1', '1.5', '4/../5', '']) {
      const error = await catchError(listTests(id))
      expect(error).toBeInstanceOf(ApiError)
      expect(error.status).toBe(404)
    }
    expect(fetchMock).not.toHaveBeenCalled()
  })

  it('não envia pedidos com uma competência desconhecida', async () => {
    const fetchMock = vi.fn()
    vi.stubGlobal('fetch', fetchMock)

    for (const competency of ['SOCIOLOGY', 'programming', '../x', 'PROGRAMMING/code']) {
      const error = await catchError(startTest(4, competency))
      expect(error).toBeInstanceOf(ApiError)
      expect(error.status).toBe(404)
    }
    expect(fetchMock).not.toHaveBeenCalled()
  })

  it('lança ApiError com o estado e os erros por campo', async () => {
    const fieldErrors = { competency: 'Ainda não há sessão deste teste' }
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(mockResponse(404, { fieldErrors })))

    const error = await catchError(getTest(4, 'PROGRAMMING'))

    expect(error).toBeInstanceOf(ApiError)
    expect(error.status).toBe(404)
    expect(error.fieldErrors).toEqual(fieldErrors)
  })

  it('usa o erro geral do backend como mensagem', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(mockResponse(403, { fieldErrors: { general: 'Access denied' } }))
    )

    const error = await catchError(listTests(4))

    expect(error.status).toBe(403)
    expect(error.message).toBe('Access denied')
  })

  it('dá uma mensagem por omissão quando a resposta de erro não tem corpo', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(mockResponse(503)))

    const error = await catchError(startTest(4, 'DATABASES'))

    expect(error.status).toBe(503)
    expect(error.message).toBe('Erro 503 ao contactar a api.')
  })

  it('converte uma falha de rede em ApiError com estado 0', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('failed to fetch')))

    const error = await catchError(listTests(4))

    expect(error).toBeInstanceOf(ApiError)
    expect(error.status).toBe(0)
  })
})
