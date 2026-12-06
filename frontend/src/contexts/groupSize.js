// os grupos têm 4 ou 5 estudantes (o backend recusa a geração com um 422 quando não é possível)
export const MIN_GROUP_SIZE = 4
export const MAX_GROUP_SIZE = 5

// diz se N estudantes se podem repartir em grupos de 4 ou 5
// ex: 8 = 4 + 4, 9 = 4 + 5, 10 = 5 + 5; já 3, 6, 7 e 11 não dão
export function canFormGroups(total) {
  if (!Number.isInteger(total) || total < MIN_GROUP_SIZE) {
    return false
  }

  // experimenta quantos grupos de 4 cabem e vê se o resto se reparte em grupos de 5
  for (let groupsOfFive = 0; groupsOfFive * MAX_GROUP_SIZE <= total; groupsOfFive++) {
    if ((total - groupsOfFive * MAX_GROUP_SIZE) % MIN_GROUP_SIZE === 0) {
      return true
    }
  }

  return false
}

// aviso para o docente quando o número escolhido não dá (ou null se está tudo bem)
// com 0 selecionados não avisa: o docente ainda não começou a escolher
export function groupSizeWarning(total) {
  if (total === 0 || canFormGroups(total)) {
    return null
  }

  if (total < MIN_GROUP_SIZE) {
    return `Com ${total} estudante${total === 1 ? '' : 's'} não é possível formar grupos: são precisos pelo menos ${MIN_GROUP_SIZE}.`
  }

  return `Com ${total} estudantes não é possível formar grupos de ${MIN_GROUP_SIZE} ou ${MAX_GROUP_SIZE}. Escolha outro número de estudantes.`
}
