// gráfico de radar em SVG puro: um eixo por competência, do centro (0) até à ponta (máximo)
// uma competência sem dados fica sem ponto e com o texto "sem dados" (nunca é mostrada como 0)

const WIDTH = 320
const HEIGHT = 270
const CENTER = { x: 160, y: 135 }
const RADIUS = 78
const LABEL_GAP = 10
const LINE_HEIGHT = 13
const MAX_CHARS = 12
// os anéis da grelha: 25 %, 50 %, 75 % e 100 % do máximo
const RINGS = [0.25, 0.5, 0.75, 1]

// parte um nome em linhas curtas, sem cortar palavras
function wrap(text) {
  const lines = []
  for (const word of text.split(' ')) {
    const last = lines.length - 1
    if (last >= 0 && `${lines[last]} ${word}`.length <= MAX_CHARS) {
      lines[last] += ` ${word}`
    } else {
      lines.push(word)
    }
  }
  return lines
}

// ponto do eixo número "index" a uma fração do raio; o primeiro eixo aponta para cima
// e os seguintes vão no sentido dos ponteiros do relógio
function pointAt(index, count, fraction, radius = RADIUS) {
  const angle = -Math.PI / 2 + (2 * Math.PI * index) / count
  const cos = Math.cos(angle)
  const sin = Math.sin(angle)
  return { x: CENTER.x + radius * fraction * cos, y: CENTER.y + radius * fraction * sin, cos, sin }
}

function toPoints(list) {
  return list.map(({ x, y }) => `${x.toFixed(1)},${y.toFixed(1)}`).join(' ')
}

function formatValue(value, max) {
  if (value === null || value === undefined) return 'sem dados'
  return `${value.toLocaleString('pt-PT', { maximumFractionDigits: 1 })}/${max}`
}

// etiqueta de um eixo: o nome em linhas curtas e, por baixo, o valor
function AxisLabel({ axis, index, count, max }) {
  const edge = pointAt(index, count, 1, RADIUS + LABEL_GAP)
  const lines = wrap(axis.label)
  const height = (lines.length + 1) * LINE_HEIGHT

  let textAnchor = 'middle'
  if (edge.cos > 0.3) textAnchor = 'start'
  if (edge.cos < -0.3) textAnchor = 'end'

  // em cima o texto fica acima do eixo, em baixo fica abaixo e dos lados fica centrado
  let top = edge.y - height / 2
  if (edge.sin < -0.3) top = edge.y - height
  if (edge.sin > 0.3) top = edge.y

  return (
    <g className="radar__label" textAnchor={textAnchor}>
      {lines.map((line, position) => (
        <text key={line} x={edge.x} y={top + (position + 1) * LINE_HEIGHT - 3}>
          {line}
        </text>
      ))}
      <text className="radar__value" x={edge.x} y={top + (lines.length + 1) * LINE_HEIGHT - 3}>
        {formatValue(axis.value, max)}
      </text>
    </g>
  )
}

// axes: [{ key, label, value }], com value entre 0 e max (ou null se não há dados)
// label: o que o gráfico mostra, lido pelos leitores de ecrã junto com os valores
function RadarChart({ axes, max = 20, label }) {
  const count = axes.length
  const hasValue = (axis) => axis.value !== null && axis.value !== undefined
  // um valor acima do máximo fica na ponta do eixo; sem valor fica no centro
  const fraction = (axis) => (hasValue(axis) ? Math.min(Math.max(axis.value / max, 0), 1) : 0)

  const description = `${label}: ${axes.map((axis) => `${axis.label} ${formatValue(axis.value, max)}`).join('; ')}`

  return (
    <svg className="radar" viewBox={`0 0 ${WIDTH} ${HEIGHT}`} role="img" aria-label={description}>
      {RINGS.map((ring) => (
        <polygon
          key={ring}
          className="radar__ring"
          points={toPoints(axes.map((_, index) => pointAt(index, count, ring)))}
        />
      ))}

      {axes.map((axis, index) => {
        const end = pointAt(index, count, 1)
        return (
          <line key={axis.key} className="radar__axis" x1={CENTER.x} y1={CENTER.y} x2={end.x.toFixed(1)} y2={end.y.toFixed(1)} />
        )
      })}

      <polygon
        className="radar__area"
        points={toPoints(axes.map((axis, index) => pointAt(index, count, fraction(axis))))}
      />

      {axes.filter(hasValue).map((axis) => {
        const index = axes.indexOf(axis)
        const point = pointAt(index, count, fraction(axis))
        return <circle key={axis.key} className="radar__dot" cx={point.x.toFixed(1)} cy={point.y.toFixed(1)} r="3.5" />
      })}

      {axes.map((axis, index) => (
        <AxisLabel key={axis.key} axis={axis} index={index} count={count} max={max} />
      ))}
    </svg>
  )
}

export default RadarChart
