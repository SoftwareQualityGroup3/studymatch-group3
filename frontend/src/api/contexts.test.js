import { afterEach, describe, expect, it, vi } from 'vitest'
import { createContext, listContexts } from './contexts'
import { ApiError } from './students'

afterEach(() => {
  vi.unstubAllGlobals()
})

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

async function catchError(promise) {
  try {
    await promise
  } catch (error) {
    return error
  }
  throw new Error('era esperado um erro e não houve nenhum')
}

const DATA = { name: 'Projeto de Software', studentIds: [1, 2, 3, 4] }

describe('api de contextos', () => {
  it('lista os contextos com get /api/grouping-contexts', async () => {
    const contexts = [{ id: 1, name: 'Projeto', studentIds: [1, 2, 3, 4] }]
    const fetchMock = vi.fn().mockResolvedValue(mockResponse(200, contexts))
    vi.stubGlobal('fetch', fetchMock)

    const result = await listContexts()

    expect(fetchMock).toHaveBeenCalledWith('/api/grouping-contexts', undefined)
    expect(result).toEqual(contexts)
  })

  it('cria o contexto com post e só envia o nome e os estudantes', async () => {
    const created = { id: 7, name: 'Projeto de Software', studentIds: [1, 2, 3, 4] }
    const fetchMock = vi.fn().mockResolvedValue(mockResponse(201, created))
    vi.stubGlobal('fetch', fetchMock)

    const result = await createContext({ ...DATA, extra: 'ignorado' })

    expect(fetchMock).toHaveBeenCalledWith('/api/grouping-contexts', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(DATA),
    })
    expect(result).toEqual(created)
  })

  it('num 409 diz que o nome já existe', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(mockResponse(409, { fieldErrors: { name: 'x' } })))

    const error = await catchError(createContext(DATA))

    expect(error).toBeInstanceOf(ApiError)
    expect(error.status).toBe(409)
    expect(error.message).toBe('Já existe um contexto com este nome.')
  })

  it('num 400 mostra o que o backend explicou', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      mockResponse(400, { fieldErrors: { general: 'Student ids must not contain repeated ids' } })))

    const error = await catchError(createContext(DATA))

    expect(error.status).toBe(400)
    expect(error.message).toBe('Student ids must not contain repeated ids')
  })

  it('num 403 diz que só os docentes criam contextos', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(mockResponse(403)))

    const error = await catchError(createContext(DATA))

    expect(error.message).toBe('Só os docentes podem criar contextos.')
  })

  it('noutros erros mostra o estado http', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(mockResponse(500)))

    const error = await catchError(listContexts())

    expect(error.message).toBe('Erro 500 ao contactar a api.')
  })

  it('sem resposta do servidor o estado fica a 0', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('falhou')))

    const error = await catchError(listContexts())

    expect(error.status).toBe(0)
    expect(error.message).toBe('Não foi possível contactar o servidor.')
  })
})
