// enunciado de uma pergunta: cada linha do texto é um parágrafo
// o texto entra sempre como texto (nunca como html)
function Statement({ text }) {
  const lines = (text ?? '').split('\n').filter((line) => line.trim() !== '')

  return (
    <div>
      {lines.map((line, index) => (
        // as linhas não mudam durante a pergunta, por isso a posição serve de chave
        <p key={index}>{line}</p>
      ))}
    </div>
  )
}

export default Statement
