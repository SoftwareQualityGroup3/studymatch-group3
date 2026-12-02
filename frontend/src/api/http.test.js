import { afterEach, describe, expect, it, vi } from 'vitest'
import { saveSession } from '../auth/session'
import { apiFetch, UNAUTHORIZED_EVENT } from './http'

const USER = { id: 1, username: 'ana', role: 'ESTUDANTE', studentId: 7 }

afterEach(() => {
  vi.unstubAllGlobals()
  sessionStorage.clear()
})

// responde com o estado que quisermos
function stubFetch(status) {
  const fetchMock = vi.fn().mockResolvedValue({ ok: status < 400, status })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

describe('apiFetch', () => {
  it('recusa endereços que não sejam da api, sem chamar o fetch', async () => {
    saveSession({ token: 'abc', user: USER })
    const fetchMock = stubFetch(200)

    for (const url of ['https://exemplo.com/api/x', '//exemplo.com/api/x', '/outra/coisa', '/api/../admin', undefined]) {
      await expect(apiFetch(url)).rejects.toThrow('Endereço da api inválido.')
    }

    // o cabeçalho de login não saiu para lado nenhum
    expect(fetchMock).not.toHaveBeenCalled()
  })

  it('sem sessão chama o fetch exatamente como recebeu', async () => {
    const fetchMock = stubFetch(200)

    await apiFetch('/api/students', undefined)

    expect(fetchMock).toHaveBeenCalledWith('/api/students', undefined)
  })

  it('com sessão junta o cabeçalho Authorization', async () => {
    saveSession({ token: 'abc', user: USER })
    const fetchMock = stubFetch(200)

    await apiFetch('/api/students', undefined)

    expect(fetchMock).toHaveBeenCalledWith('/api/students', {
      headers: { Authorization: 'Basic abc' },
    })
  })

  it('mantém os outros cabeçalhos e o corpo do pedido', async () => {
    saveSession({ token: 'abc', user: USER })
    const fetchMock = stubFetch(200)

    await apiFetch('/api/students', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: '{}',
    })

    expect(fetchMock).toHaveBeenCalledWith('/api/students', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: 'Basic abc' },
      body: '{}',
    })
  })

  it('num 401 com sessão apaga a sessão e avisa a aplicação', async () => {
    saveSession({ token: 'abc', user: USER })
    stubFetch(401)
    const listener = vi.fn()
    window.addEventListener(UNAUTHORIZED_EVENT, listener)

    await apiFetch('/api/students')

    window.removeEventListener(UNAUTHORIZED_EVENT, listener)
    expect(listener).toHaveBeenCalledTimes(1)
    expect(sessionStorage.length).toBe(0)
  })

  it('num 401 sem sessão não avisa ninguém', async () => {
    stubFetch(401)
    const listener = vi.fn()
    window.addEventListener(UNAUTHORIZED_EVENT, listener)

    await apiFetch('/api/students')

    window.removeEventListener(UNAUTHORIZED_EVENT, listener)
    expect(listener).not.toHaveBeenCalled()
  })

  it('num 403 mantém a sessão', async () => {
    saveSession({ token: 'abc', user: USER })
    stubFetch(403)

    await apiFetch('/api/students')

    expect(sessionStorage.length).toBe(1)
  })
})
