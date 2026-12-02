import { afterEach, describe, expect, it } from 'vitest'
import { authHeader, clearSession, encodeBasic, loadSession, saveSession } from './session'

const USER = { id: 1, username: 'ana', role: 'ESTUDANTE', studentId: 7 }

afterEach(() => {
  sessionStorage.clear()
})

describe('sessão', () => {
  it('codifica as credenciais no formato do HTTP Basic', () => {
    expect(encodeBasic('ana', 'segredo')).toBe(btoa('ana:segredo'))
  })

  it('aceita palavras-passe com acentos', () => {
    const token = encodeBasic('ana', 'pássaro')

    // desfaz a codificação para confirmar que o texto não se perdeu
    const bytes = Uint8Array.from(atob(token), (c) => c.charCodeAt(0))
    expect(new TextDecoder().decode(bytes)).toBe('ana:pássaro')
  })

  it('guarda e lê a sessão', () => {
    saveSession({ token: 'abc', user: USER })

    expect(loadSession()).toEqual({ token: 'abc', user: USER })
  })

  it('só usa o sessionStorage, nunca o localStorage', () => {
    saveSession({ token: 'abc', user: USER })

    expect(localStorage.length).toBe(0)
    expect(sessionStorage.length).toBe(1)
  })

  it('apaga a sessão', () => {
    saveSession({ token: 'abc', user: USER })

    clearSession()

    expect(loadSession()).toBeNull()
  })

  it('ignora uma sessão estragada', () => {
    sessionStorage.setItem('studymatch.session', 'isto não é json')

    expect(loadSession()).toBeNull()
  })

  it('ignora uma sessão sem token ou sem papel', () => {
    sessionStorage.setItem('studymatch.session', JSON.stringify({ token: 'abc', user: {} }))

    expect(loadSession()).toBeNull()
  })

  it('só devolve o cabeçalho quando há sessão', () => {
    expect(authHeader()).toBeNull()

    saveSession({ token: 'abc', user: USER })

    expect(authHeader()).toBe('Basic abc')
  })
})
