import { useState } from 'react'
import Statement from './Statement'

// problema de Programação: enunciado, exemplos (só para ler) e um editor simples
// a textarea já é monoespaçada no browser, por isso não precisa de nenhuma dependência
function ProgrammingQuestion({ item, disabled, onSubmitCode, onDontKnow }) {
  const [code, setCode] = useState('')
  const programming = item.programming

  return (
    <div>
      <Statement text={item.statement} />

      {programming?.signature && (
        <p>
          Assinatura: <code>{programming.signature}</code>
        </p>
      )}

      {programming?.examples?.length > 0 && (
        <>
          <h4>Exemplos</h4>
          <ul>
            {programming.examples.map((example) => (
              <li key={`${example.input}->${example.output}`}>
                Entrada: <code>{example.input}</code> | Saída esperada: <code>{example.output}</code>
              </li>
            ))}
          </ul>
        </>
      )}

      <div>
        <label htmlFor="code">O seu código</label>
      </div>
      <textarea
        id="code"
        className="code-editor"
        rows={16}
        cols={80}
        spellCheck={false}
        value={code}
        disabled={disabled}
        onChange={(event) => setCode(event.target.value)}
      />

      <p className="muted">Só pode submeter uma vez por problema. Os testes que avaliam o código não são mostrados.</p>

      <div className="actions">
        <button type="button" disabled={disabled || code.trim() === ''} onClick={() => onSubmitCode(code)}>
          Submeter
        </button>
        <button type="button" className="button--secondary" disabled={disabled} onClick={onDontKnow}>
          Não sei
        </button>
      </div>
    </div>
  )
}

export default ProgrammingQuestion
