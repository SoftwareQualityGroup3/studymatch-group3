// as quatro competências, com o mesmo nome que o backend usa (enum Competency)
// a ordem desta lista é a ordem em que aparecem no ecrã
export const COMPETENCIES = [
  { key: 'PROGRAMMING', label: 'Programação' },
  { key: 'MATHEMATICS', label: 'Matemática' },
  { key: 'DATABASES', label: 'Bases de dados' },
  { key: 'SOFTWARE_ENGINEERING', label: 'Engenharia de software' },
]

// o que o estudante tem de saber antes de começar: quantos itens e quanto tempo por item
// são os valores de TestRules, no backend; o tempo que conta é sempre o do servidor
export const TEST_INFO = {
  PROGRAMMING: { items: 4, secondsPerItem: 600 },
  MATHEMATICS: { items: 20, secondsPerItem: 90 },
  DATABASES: { items: 20, secondsPerItem: 60 },
  SOFTWARE_ENGINEERING: { items: 20, secondsPerItem: 60 },
}

// a resposta "Não sei" tem este valor no backend
export const DONT_KNOW = 'DONT_KNOW'

export function isCompetency(key) {
  return COMPETENCIES.some((competency) => competency.key === key)
}

export function competencyLabel(key) {
  return COMPETENCIES.find((competency) => competency.key === key)?.label ?? key
}

// duração para ler, ex: 90 -> "1 min 30 s", 600 -> "10 min", 45 -> "45 s"
export function formatDuration(totalSeconds) {
  const minutes = Math.floor(totalSeconds / 60)
  const seconds = totalSeconds % 60

  if (minutes === 0) return `${seconds} s`
  return seconds === 0 ? `${minutes} min` : `${minutes} min ${seconds} s`
}

// relógio do cronómetro, ex: 83 -> "01:23"
export function formatClock(totalSeconds) {
  const minutes = Math.floor(totalSeconds / 60)
  const seconds = totalSeconds % 60

  return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`
}

// nota em texto, ex: 15.4 -> "15.40 / 20"
export function formatScore(score) {
  return `${Number(score).toFixed(2)} / 20`
}
