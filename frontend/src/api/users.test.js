import { afterEach, describe, expect, it, vi } from 'vitest'
import { ApiError } from './students'
import { createUser } from './users'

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

const DATA = { username: 'ana', password: 'segredo123', role: 'ESTUDANTE', studentId: 7 }

describe('api de utilizadores', () => {
  it('cria o utilizador com post /api/users', async () => {
    const created = { id: 5, username: 'ana', role: 'ESTUDANTE', studentId: 7 }
    const fetchMock = vi.fn().mockResolvedValue(mockResponse(201, created))
    vi.stubGlobal('fetch', fetchMock)

    const result = await createUser(DATA)

    expect(fetchMock).toHaveBeenCalledWith('/api/users', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(DATA),
    })
    expect(result).toEqual(created)
  })

  it('num 400 mostra o que o backend explicou', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      mockResponse(400, { fieldErrors: { password: 'password must have between 8 and 72 characters' } })))

    const error = await catchError(createUser(DATA))

    expect(error).toBeInstanceOf(ApiError)
    expect(error.status).toBe(400)
    expect(error.message).toBe('password must have between 8 and 72 characters')
  })

  it('num 409 diz que o nome já existe', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(mockResponse(409, { fieldErrors: { general: 'x' } })))

    const error = await catchError(createUser(DATA))

    expect(error.message).toBe('Já existe um utilizador com este nome.')
  })

  it('num 403 diz que não tem permissão', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(mockResponse(403)))

    const error = await catchError(createUser(DATA))

    expect(error.message).toBe('Não tem permissão para criar utilizadores.')
  })

  it('sem resposta do servidor o estado fica a 0', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('falhou')))

    const error = await catchError(createUser(DATA))

    expect(error.status).toBe(0)
    expect(error.message).toBe('Não foi possível contactar o servidor.')
  })
})
