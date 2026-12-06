import { competencyLabel, formatNumber } from './labels'

// mapa de ajuda de um grupo: quem ajuda quem, em que competência e quantos pontos
function HelpMap({ items }) {
  if (items.length === 0) {
    return <p>Não há relações de ajuda identificadas.</p>
  }

  return (
    <ul>
      {items.map((item, index) => (
        <li key={`${item.helperName}-${item.helpedName}-${index}`}>
          {item.helperName} → {item.helpedName} · {competencyLabel(item.competency)} · +
          {formatNumber(item.points, 1)}
        </li>
      ))}
    </ul>
  )
}

export default HelpMap
