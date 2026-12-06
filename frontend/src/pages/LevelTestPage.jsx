import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { answerItem, getTest, startTest, submitCode } from '../api/levelTests'
import ChoiceQuestion from '../components/ChoiceQuestion'
import ProgrammingQuestion from '../components/ProgrammingQuestion'
import {
  competencyLabel,
  DONT_KNOW,
  formatClock,
  formatDuration,
  formatScore,
  isCompetency,
  TEST_INFO,
} from '../levelTests/constants'
import useCountdown from '../levelTests/useCountdown'

// espera depois do fim do tempo antes de pedir o estado ao servidor
// o servidor ainda aceita a resposta durante uns segundos de tolerância
const EXPIRY_CHECK_MS = 3000

// aviso do tempo para leitores de ecrã: o cronómetro muda todos os segundos e não pode ser
// lido sempre, por isso só se anuncia quando faltam 60, 30 e 10 segundos e quando acaba
// (a frase só muda nesses momentos, por isso só aí é lida) (WCAG 4.1.3)
function timeWarning(remaining, expired) {
  if (expired) return 'Tempo esgotado.'
  if (remaining === null) return ''
  if (remaining <= 10) return 'Restam 10 segundos.'
  if (remaining <= 30) return 'Restam 30 segundos.'
  if (remaining <= 60) return 'Restam 60 segundos.'
  return ''
}

// em que ecrã está, a partir do estado da sessão que o backend devolve
// um teste terminado não tem item atual
function screenFor(session) {
  if (session.status === 'FINISHED' || !session.currentItem) {
    return { phase: 'result', session }
  }
  return { phase: 'question', session, submission: null }
}

// texto do erro de uma ação (começar, responder, submeter)
function actionErrorMessage(error) {
  switch (error.status) {
    case 0:
      return 'Não foi possível contactar o servidor.'
    case 403:
      return 'Só o próprio estudante pode fazer os seus testes de nível.'
    case 503:
      return 'Este teste não está disponível neste momento. Tente mais tarde.'
    default:
      return 'Não foi possível concluir a operação. Tente outra vez.'
  }
}

// ecrã de um teste de nível (S3-04): aviso inicial, perguntas, cronómetro e resultado
// não há botão de voltar durante o teste; ao reabrir a página retoma a sessão em curso
function LevelTestPage() {
  const { id, competency } = useParams()
  const validCompetency = isCompetency(competency)
  const label = competencyLabel(competency)

  const [screen, setScreen] = useState({ phase: 'loading' })
  // erro da última ação; não tira o estudante do ecrã onde está
  const [actionError, setActionError] = useState('')
  const [busy, setBusy] = useState(false)
  // conta as vezes que se pediu o estado depois de o tempo acabar
  const [expiryChecks, setExpiryChecks] = useState(0)

  const item = screen.phase === 'question' ? screen.session.currentItem : null
  const remaining = useCountdown(screen.submission ? null : item?.deadline)
  const expired = remaining === 0

  // abre a página: retoma a sessão em curso, mostra o resultado ou o aviso inicial
  useEffect(() => {
    if (!validCompetency) return undefined

    // fica true se a página mudar antes da resposta chegar
    let ignore = false

    async function load() {
      try {
        const session = await getTest(id, competency)
        if (!ignore) setScreen(screenFor(session))
      } catch (e) {
        if (ignore) return
        // 404 com o campo "competency" é um teste que ainda não foi começado
        if (e.status === 404 && e.fieldErrors?.competency) {
          setScreen({ phase: 'intro' })
        } else if (e.status === 404) {
          setScreen({ phase: 'error', message: 'Estudante não encontrado.' })
        } else {
          setScreen({ phase: 'error', message: actionErrorMessage(e) })
        }
      }
    }

    void load()

    return () => {
      ignore = true
    }
  }, [id, competency, validCompetency])

  // o tempo do item acabou: o servidor passa-o a "em branco" e mostra o seguinte
  // tenta outra vez se o servidor ainda estiver dentro da tolerância
  useEffect(() => {
    if (!expired || !item) return undefined

    let ignore = false
    const timer = setTimeout(async () => {
      try {
        const session = await getTest(id, competency)
        if (!ignore) setScreen(screenFor(session))
      } catch {
        // fica no mesmo ecrã e tenta outra vez
      }
      if (!ignore) setExpiryChecks((count) => count + 1)
    }, EXPIRY_CHECK_MS)

    return () => {
      ignore = true
      clearTimeout(timer)
    }
  }, [expired, item, id, competency, expiryChecks])

  // corre uma ação sobre o teste e trata os erros do mesmo modo em todas
  async function run(action) {
    setBusy(true)
    setActionError('')
    try {
      await action()
    } catch (e) {
      if (e.status === 409) {
        // teste já terminado ou item que já não é o atual: volta a pedir o estado verdadeiro
        await reload()
      } else {
        setActionError(actionErrorMessage(e))
      }
    } finally {
      setBusy(false)
    }
  }

  async function reload() {
    try {
      setScreen(screenFor(await getTest(id, competency)))
    } catch (e) {
      setActionError(actionErrorMessage(e))
    }
  }

  function handleStart() {
    return run(async () => setScreen(screenFor(await startTest(id, competency))))
  }

  function handleAnswer(answer) {
    return run(async () => {
      const session = await answerItem(id, competency, item.position, answer)
      setScreen(screenFor(session))
    })
  }

  function handleSubmitCode(code) {
    return run(async () => {
      const submission = await submitCode(id, item.position, code)
      // mostra o resultado antes de passar ao problema seguinte
      setScreen({ ...screen, submission })
    })
  }

  // depois de ver o resultado da submissão passa ao problema seguinte (ou ao resultado final)
  function handleContinue() {
    setScreen(screenFor(screen.submission.session))
  }

  if (!validCompetency) {
    return (
      <section>
        <p role="alert" className="alert alert--danger">Teste não encontrado.</p>
        <Link to={`/students/${id}`}>Voltar ao perfil</Link>
      </section>
    )
  }

  const info = TEST_INFO[competency]

  return (
    <section>
      <h2>Teste de nível: {label}</h2>

      {screen.phase === 'loading' && <p role="status" className="muted">A carregar...</p>}

      {screen.phase === 'error' && (
        <>
          <p role="alert" className="alert alert--danger">{screen.message}</p>
          <Link to={`/students/${id}`}>Voltar ao perfil</Link>
        </>
      )}

      {screen.phase === 'intro' && (
        <>
          <div className="card">
            <p>
              Este teste tem {info.items} {competency === 'PROGRAMMING' ? 'problemas' : 'perguntas'} e cada uma tem
              um tempo limite de {formatDuration(info.secondsPerItem)}. O tempo é medido pelo servidor e conta
              desde que a pergunta aparece.
            </p>
            <p>
              Não pode voltar atrás: depois de responder a uma pergunta não a pode mudar. Uma pergunta sem resposta
              no tempo certo fica em branco. Só pode fazer este teste uma vez.
            </p>
            {competency === 'MATHEMATICS' && <p>Resolva no papel.</p>}
          </div>

          <div className="actions">
            <button type="button" disabled={busy} onClick={handleStart}>
              {busy ? 'A começar...' : 'Começar o teste'}
            </button>
            <Link to={`/students/${id}`}>Voltar ao perfil</Link>
          </div>
        </>
      )}

      {screen.phase === 'question' && (
        <>
          <p>
            {competency === 'PROGRAMMING' ? 'Problema' : 'Pergunta'} {item.position} / {item.totalItems}
          </p>
          <progress aria-label="Progresso do teste" max={item.totalItems} value={item.position} />

          {!screen.submission && remaining !== null && (
            <p role="timer" className="timer">
              Tempo restante: {formatClock(remaining)}
              {expired && ' — tempo esgotado, a passar à seguinte...'}
            </p>
          )}

          {!screen.submission && remaining !== null && (
            <div className="sr-only" aria-live="polite" aria-atomic="true">
              {timeWarning(remaining, expired)}
            </div>
          )}

          {competency === 'MATHEMATICS' && <p className="alert">Resolva no papel.</p>}

          {screen.submission && (
            <SubmissionResult submission={screen.submission} onContinue={handleContinue} />
          )}

          {!screen.submission && competency === 'PROGRAMMING' && (
            <ProgrammingQuestion
              key={item.position}
              item={item}
              disabled={busy || expired}
              onSubmitCode={handleSubmitCode}
              onDontKnow={() => handleAnswer(DONT_KNOW)}
            />
          )}

          {!screen.submission && competency !== 'PROGRAMMING' && (
            <ChoiceQuestion
              key={item.position}
              item={item}
              disabled={busy || expired}
              onAnswer={handleAnswer}
            />
          )}
        </>
      )}

      {screen.phase === 'result' && (
        <>
          <div className="card">
            <p>Teste terminado.</p>
            <p>Resultado: {formatScore(screen.session.score)}</p>
          </div>
          <div className="actions">
            <Link to={`/students/${id}`}>Voltar ao perfil</Link>
          </div>
        </>
      )}

      {actionError && <p role="alert" className="alert alert--danger">{actionError}</p>}
    </section>
  )
}

// resultado de uma submissão de código: só contagens e o erro de compilação
// os testes que avaliam o código nunca vão para o browser
function SubmissionResult({ submission, onContinue }) {
  const last = submission.session.status === 'FINISHED'

  return (
    <div className="card">
      {submission.expired ? (
        <p>O tempo acabou antes de o código chegar: não foi avaliado.</p>
      ) : (
        <p>
          Passou {submission.passedTests} de {submission.totalTests} testes.
        </p>
      )}

      {submission.compilationError && (
        <>
          <p role="alert" className="alert alert--danger">O código não compilou:</p>
          <pre>{submission.compilationError}</pre>
        </>
      )}

      <button type="button" onClick={onContinue}>
        {last ? 'Ver resultado' : 'Continuar'}
      </button>
    </div>
  )
}

export default LevelTestPage
