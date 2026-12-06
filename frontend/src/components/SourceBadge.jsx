import { SOURCE_LABELS } from './labels'

// classe do selo por origem; o texto diz sempre a origem, a cor só reforça
const SOURCE_CLASSES = {
  ACADEMIC: 'badge--info',
  TEST: 'badge--success',
  MIXED: '',
}

// selo com a origem de uma pontuação (notas, teste de nível ou ambos)
function SourceBadge({ source }) {
  const className = ['badge', SOURCE_CLASSES[source]].filter(Boolean).join(' ')

  return <span className={className}>{SOURCE_LABELS[source] ?? source}</span>
}

export default SourceBadge
