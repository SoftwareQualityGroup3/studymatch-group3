import { apiFetch } from './http'
import { ApiError } from './students'
import { isCompetency } from '../levelTests/constants'

// faz o pedido e converte qualquer falha num erro da api
// o backend manda os erros num objeto com um texto por campo (fieldErrors)
async function request(url, options) {
  let response
  try {
    response = await apiFetch(url, options)
  } catch {
    throw new ApiError(0, 'Não foi possível contactar o servidor.')
  }

  let body = null
  try {
    body = await response.json()
  } catch {
    // resposta vazia ou que não é json
  }

  if (!response.ok) {
    const fieldErrors = body?.fieldErrors ?? {}
    throw new ApiError(
      response.status,
      fieldErrors.general ?? `Erro ${response.status} ao contactar a api.`,
      fieldErrors
    )
  }

  return body
}

// o id e a competência vêm do endereço da página: só entram no pedido se forem válidos
function testsUrl(studentId, competency) {
  const id = Number(studentId)
  if (!Number.isInteger(id) || id < 1) {
    throw new ApiError(404, 'Estudante não encontrado.')
  }

  if (competency === undefined) return `/api/students/${id}/tests`

  if (!isCompetency(competency)) {
    throw new ApiError(404, 'Teste não encontrado.')
  }
  return `/api/students/${id}/tests/${competency}`
}

function jsonOptions(method, data) {
  return {
    method,
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
  }
}

// get /api/students/{id}/tests: um resultado por teste já começado
// cada um: { competency, status (IN_PROGRESS ou FINISHED), startedAt, finishedAt, score }
export async function listTests(studentId) {
  return request(testsUrl(studentId))
}

// post /api/students/{id}/tests/{competency}: começa o teste, ou retoma o que está a decorrer
// devolve { sessionId, competency, status, currentItem, score }
export async function startTest(studentId, competency) {
  return request(testsUrl(studentId, competency), { method: 'POST' })
}

// get /api/students/{id}/tests/{competency}: o estado da sessão, para retomar
// 404 com fieldErrors.competency quer dizer que o teste ainda não foi começado
export async function getTest(studentId, competency) {
  return request(testsUrl(studentId, competency))
}

// put .../answer: responde ao item atual (A, B, C, D ou DONT_KNOW)
export async function answerItem(studentId, competency, position, answer) {
  return request(`${testsUrl(studentId, competency)}/answer`, jsonOptions('PUT', { position, answer }))
}

// put .../PROGRAMMING/code: envia o código do problema atual (uma só vez por problema)
// devolve { passedTests, totalTests, compilationError, expired, session }
export async function submitCode(studentId, position, code) {
  return request(`${testsUrl(studentId, 'PROGRAMMING')}/code`, jsonOptions('PUT', { position, code }))
}
