// textos que o backend envia como enum e que os componentes do design system mostram
export const COMPETENCY_LABELS = {
  PROGRAMMING: 'Programação',
  MATHEMATICS: 'Matemática',
  DATABASES: 'Bases de dados',
  SOFTWARE_ENGINEERING: 'Engenharia de software',
}

export const SOURCE_LABELS = {
  ACADEMIC: 'Notas',
  TEST: 'Teste de nível',
  MIXED: 'Notas e teste',
}

export function competencyLabel(competency) {
  return COMPETENCY_LABELS[competency] ?? competency
}

export function formatNumber(value, decimals) {
  return Number(value).toLocaleString('pt-PT', { maximumFractionDigits: decimals })
}
