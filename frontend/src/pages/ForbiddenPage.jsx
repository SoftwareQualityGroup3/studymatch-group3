// mostrado quando o utilizador está autenticado mas o papel não permite ver a página (o 403 do backend)
function ForbiddenPage() {
  return (
    <section>
      <h2>Sem permissão</h2>
      <p role="alert" className="alert alert--warning">O seu perfil não tem permissão para aceder a esta página.</p>
    </section>
  )
}

export default ForbiddenPage
