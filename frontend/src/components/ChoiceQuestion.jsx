import { useState } from 'react'
import { DONT_KNOW } from '../levelTests/constants'
import Statement from './Statement'

// pergunta de escolha múltipla: as opções do backend mais "Não sei"
// a escolha só vai para o servidor ao carregar em "Responder"
function ChoiceQuestion({ item, disabled, onAnswer }) {
  const [selected, setSelected] = useState('')
  const options = [...item.options, { id: DONT_KNOW, text: 'Não sei' }]

  function handleSubmit(event) {
    event.preventDefault()
    onAnswer(selected)
  }

  return (
    <form className="form" onSubmit={handleSubmit}>
      <Statement text={item.statement} />

      <fieldset disabled={disabled}>
        <legend>Escolha uma opção</legend>

        {options.map((option) => (
          <div key={option.id}>
            <label className="option">
              <input
                type="radio"
                name="answer"
                value={option.id}
                checked={selected === option.id}
                onChange={() => setSelected(option.id)}
              />{' '}
              {option.id === DONT_KNOW ? option.text : `${option.id}. ${option.text}`}
            </label>
          </div>
        ))}
      </fieldset>

      <button type="submit" disabled={disabled || selected === ''}>
        Responder
      </button>
    </form>
  )
}

export default ChoiceQuestion
