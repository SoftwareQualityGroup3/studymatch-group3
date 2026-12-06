import { useEffect, useRef, useState } from 'react'
import { useLocation } from 'react-router-dom'
import { documentTitleFor, pageNameFor } from '../a11y/pageTitles'

// id da zona principal; o link "Saltar para o conteúdo" e o foco depois de mudar de página vão para aqui
export const MAIN_ID = 'conteudo'

// numa aplicação de uma só página o browser não avisa quando se muda de página:
// põe o título certo no separador (WCAG 2.4.2), passa o foco para o conteúdo e anuncia
// o nome da página a quem usa leitor de ecrã (WCAG 4.1.3)
function RouteAnnouncer() {
  const { pathname } = useLocation()
  const [announcement, setAnnouncement] = useState('')
  // na primeira abertura o leitor de ecrã já lê o título; só se anuncia depois de navegar
  const firstRender = useRef(true)

  useEffect(() => {
    document.title = documentTitleFor(pathname)

    if (firstRender.current) {
      firstRender.current = false
      return
    }

    document.getElementById(MAIN_ID)?.focus()
    setAnnouncement(pageNameFor(pathname) ?? '')
  }, [pathname])

  return (
    <div className="sr-only" aria-live="polite" aria-atomic="true">
      {announcement}
    </div>
  )
}

export default RouteAnnouncer
