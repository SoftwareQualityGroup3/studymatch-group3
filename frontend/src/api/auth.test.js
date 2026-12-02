import { afterEach, describe, expect, it, vi } from 'vitest'
import { fetchCurrentUser, LoginError } from './auth'

afterEach(() => {
  vi.unstubAllGlobals()
})

// apanha o erro lançado para o podermos inspecionar
async function catchError(promise) {
  try {
    await promise
  } catch (error) {
    return error
  }
  throw new Error('era esperado um erro e não houve nenhum')
}

describe('fetchCurrentUser', () => {
  it('pede /api/me com as credenciais e devolve o utilizador', async () => {
    const user = { id: 1, username: 'ana', role: 'ESTUDANTE', studentId: 7 }
    const fetchMock = vi.fn().mockResolvedValue({ ok: true, status: 200, json: async () => user })
    vi.stubGlobal('fetch', fetchMock)

    const result = await fetchCurrentUser('abc')

    expect(fetchMock).toHaveBeenCalledWith('/api/me', { headers: { Authorization: 'Basic abc' } })
    expect(result).toEqual(user)
  })

  it('num 401 diz que as credenciais estão incorretas', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: false, status: 401 }))

    const error = await catchError(fetchCurrentUser('abc'))

    expect(error).toBeInstanceOf(LoginError)
    expect(error.status).toBe(401)
    expect(error.message).toBe('Utilizador ou palavra-passe incorretos.')
  })

  it('noutro erro do servidor mostra o estado', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: false, status: 500 }))

    const error = await catchError(fetchCurrentUser('abc'))

    expect(error.status).toBe(500)
    expect(error.message).toBe('Erro 500 ao iniciar sessão.')
  })

  it('sem resposta do servidor diz que não o conseguiu contactar', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('falhou')))

    const error = await catchError(fetchCurrentUser('abc'))

    expect(error.status).toBe(0)
    expect(error.message).toBe('Não foi possível contactar o servidor.')
  })
})
