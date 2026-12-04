import { ApiError } from './students'

async function request(url, options) {
  let response

  try {
    response = await fetch(url, options)
  } catch {
    throw new ApiError(0, 'Não foi possível contactar o servidor.')
  }

  let body = null
  try {
    body = await response.json()
  } catch {
    // Algumas respostas de erro podem não ter corpo JSON.
  }

  if (!response.ok) {
    const message =
      body?.fieldErrors?.general ??
      body?.message ??
      (response.status === 422
        ? 'Não foi possível gerar grupos com esta configuração.'
        : `Erro ${response.status} ao contactar a API.`)

    throw new ApiError(response.status, message, body?.fieldErrors ?? {})
  }

  return body
}

export function listGenerations(contextId) {
  return request(`/api/grouping-contexts/${contextId}/generations`)
}

export function getGeneration(generationId) {
  return request(`/api/generations/${generationId}`)
}

export function generateGroups(contextId) {
  return request(`/api/grouping-contexts/${contextId}/generate`, {
    method: 'POST',
  })
}
