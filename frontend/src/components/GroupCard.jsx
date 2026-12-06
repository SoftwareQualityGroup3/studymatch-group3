import BusIndicator from './BusIndicator'
import HelpMap from './HelpMap'
import SourceBadge from './SourceBadge'
import { competencyLabel, formatNumber } from './labels'

// cartão de um grupo gerado, com os mesmos dados que a página de grupos mostra
function GroupCard({ group }) {
  const { explanation, scoreTerms } = group

  return (
    <article className="card">
      <h3>Grupo {group.number}</h3>
      <p>Score: {group.score}/100</p>

      <h4>Composição</h4>
      <ul>
        {group.members.map((member) => (
          <li key={member.id}>
            <strong>{member.name}</strong>
            {member.profileSummary?.length > 0 ? (
              <ul>
                {member.profileSummary.map((profile) => (
                  <li key={profile.competency}>
                    {competencyLabel(profile.competency)}: {formatNumber(profile.level, 1)}/20;{' '}
                    <SourceBadge source={profile.source} />; confiança:{' '}
                    {Math.round(profile.confidence * 100)}%
                  </li>
                ))}
              </ul>
            ) : (
              <p>Sem evidência de competências — acolhido neste grupo.</p>
            )}
          </li>
        ))}
      </ul>

      <h4>Contributos para J</h4>
      <ul>
        <li>Troca: {formatNumber(scoreTerms.troca, 2)}</li>
        <li>Resiliência: {formatNumber(scoreTerms.resiliencia, 2)}</li>
        <li>Equilíbrio: {formatNumber(scoreTerms.equilibrio, 2)}</li>
        <li>Repetição: {formatNumber(scoreTerms.repeticao, 2)}</li>
      </ul>

      <h4>Mapa de ajuda</h4>
      <HelpMap items={explanation.helpMap} />

      <h4>Resiliência por competência</h4>
      <ul>
        {explanation.resilience.map((item) => (
          <li key={item.competency}>
            {competencyLabel(item.competency)}: <BusIndicator status={item.status} /> (
            {item.strongMembers} membros fortes)
          </li>
        ))}
      </ul>

      {explanation.reasons.length > 0 && (
        <>
          <h4>Porquê este grupo?</h4>
          <ul>
            {explanation.reasons.map((reason) => (
              <li key={reason}>{reason}</li>
            ))}
          </ul>
        </>
      )}

      {explanation.welcomedStudents.length > 0 && (
        <p>Nota de acolhimento: estudantes sem evidência foram distribuídos pelo grupo.</p>
      )}
    </article>
  )
}

export default GroupCard
