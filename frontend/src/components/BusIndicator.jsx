// resiliência de uma competência (fator autocarro): a cor nunca aparece sozinha
const RESILIENCE = {
  GREEN: { icon: '🟢', label: 'Verde — 2 ou mais membros fortes', className: 'badge--success' },
  YELLOW: { icon: '🟡', label: 'Amarelo — 1 membro forte', className: 'badge--warning' },
  RED: { icon: '🔴', label: 'Vermelho — nenhum membro forte', className: 'badge--danger' },
}

// indicador verde, amarelo ou vermelho, sempre com o texto ao lado
function BusIndicator({ status }) {
  const info = RESILIENCE[status]

  if (!info) {
    return <span className="badge">{status}</span>
  }

  return (
    <span className={`badge ${info.className}`}>
      <span aria-hidden="true">{info.icon} </span>
      {info.label}
    </span>
  )
}

export default BusIndicator
