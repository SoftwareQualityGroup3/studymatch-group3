import { afterEach, describe, expect, it, vi } from 'vitest'
import { listMyGroups } from './groups'
import { ApiError } from './students'

afterEach(() => {
  vi.unstubAllGlobals()
})

function mockResponse(status, body) {
  return {
    ok: status >= 200 && status < 300,
    status,
    json: async () => body,
  }
}

// espera o erro de uma promessa
async function catchError(promise) {
  try {
    await promise
  } catch (error) {
    return error
  }
  throw new Error('era esperado um erro e não houve nenhum')
}

describe('api dos meus grupos', () => {
  it('pede get /api/me/groups, sem mandar nenhum id, e devolve a lista', async () => {
    const groups = [{ contextId: 1, groupNumber: 2, memberNames: ['Ana', 'Rui'] }]
    const fetchMock = vi.fn().mockResolvedValue(mockResponse(200, groups))
    vi.stubGlobal('fetch', fetchMock)

    const result = await listMyGroups()

    expect(fetchMock).toHaveBeenCalledWith('/api/me/groups', undefined)
    expect(result).toEqual(groups)
  })

  it('num 403 diz que só os estudantes veem os seus grupos', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(mockResponse(403, {})))

    const error = await catchError(listMyGroups())

    expect(error).toBeInstanceOf(ApiError)
    expect(error.status).toBe(403)
    expect(error.message).toBe('Só os estudantes podem ver os seus grupos.')
  })

  it('num erro do servidor usa o texto padrão com o código', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(mockResponse(500, {})))

    const error = await catchError(listMyGroups())

    expect(error.status).toBe(500)
    expect(error.message).toBe('Erro 500 ao contactar a api.')
  })

  it('sem rede dá o erro de ligação', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('falhou')))

    const error = await catchError(listMyGroups())

    expect(error.status).toBe(0)
    expect(error.message).toBe('Não foi possível contactar o servidor.')
  })
})
