import { useEffect, useState } from 'react'

// segundos que faltam até ao prazo (texto de data do backend), atualizados a cada segundo
// devolve null enquanto não houver prazo; o prazo vem do servidor, que é quem manda no tempo
function useCountdown(deadline) {
  const [now, setNow] = useState(() => Date.now())

  useEffect(() => {
    if (!deadline) return undefined

    // um prazo novo começa já com a hora certa
    setNow(Date.now())
    const timer = setInterval(() => setNow(Date.now()), 1000)

    return () => clearInterval(timer)
  }, [deadline])

  if (!deadline) return null

  return Math.max(0, Math.ceil((Date.parse(deadline) - now) / 1000))
}

export default useCountdown
