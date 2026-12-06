import { describe, expect, it } from 'vitest'
import { documentTitleFor, pageNameFor } from './pageTitles'

describe('pageTitles', () => {
  it('dá um nome diferente a cada página', () => {
    expect(pageNameFor('/login')).toBe('Entrar')
    expect(pageNameFor('/students')).toBe('Estudantes')
    expect(pageNameFor('/students/4')).toBe('Perfil do estudante')
    expect(pageNameFor('/students/4/edit')).toBe('Editar estudante')
    expect(pageNameFor('/students/4/tests/MATHEMATICS')).toBe('Teste de nível')
    expect(pageNameFor('/my-tests')).toBe('Testes de nível')
    expect(pageNameFor('/my-groups')).toBe('Os meus grupos')
    expect(pageNameFor('/contexts')).toBe('Contextos')
    expect(pageNameFor('/grouping-contexts/9/groups')).toBe('Grupos gerados')
    expect(pageNameFor('/health')).toBe('Estado do sistema')
  })

  it('o /students/new é "Novo estudante" e não um estudante com o id "new"', () => {
    expect(pageNameFor('/students/new')).toBe('Novo estudante')
    expect(pageNameFor('/contexts/new')).toBe('Novo contexto')
    expect(pageNameFor('/users/new')).toBe('Novo utilizador')
  })

  it('junta o nome da aplicação ao título', () => {
    expect(documentTitleFor('/students')).toBe('Estudantes · StudyMatch')
  })

  it('um endereço desconhecido fica só com o nome da aplicação', () => {
    expect(pageNameFor('/nao-existe')).toBeNull()
    expect(documentTitleFor('/nao-existe')).toBe('StudyMatch')
  })
})
