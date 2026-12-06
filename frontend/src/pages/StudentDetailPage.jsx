import { Link, useLocation, useParams } from 'react-router-dom'
import useStudent from '../hooks/useStudent'
import AcademicHistorySection from '../components/AcademicHistorySection'
import ProfileSection from '../components/ProfileSection'
import LevelTestsSection from '../components/LevelTestsSection'
import { canListStudents, canManageStudents, canTakeTests, currentUser } from '../auth/permissions'

function StudentDetailPage() {
  // lê o id que vem no endereço, tipo /students/4
  const { id } = useParams()

  // a página de criar ou editar manda aqui a mensagem de sucesso
  const success = useLocation().state?.success

  // vai buscar o estudante ao backend
  const { student, loading, error } = useStudent(id)

  // cada papel só vê os controlos que o backend deixa usar
  const user = currentUser()

  return (
    <section>
      {/* só quem lista estudantes tem uma lista para onde voltar */}
      {canListStudents(user) && <Link to="/students">Voltar à lista</Link>}

      {/* só aparece enquanto espera pela resposta */}
      {loading && <p role="status" className="muted">A carregar...</p>}

      {success && <p role="status" className="alert alert--success">{success}</p>}

      {/* só aparece se não conseguiu carregar o estudante */}
      {error && <p role="alert" className="alert alert--danger">{error}</p>}

      {/* só mostra os dados depois de o estudante chegar */}
      {student && (
        <>
          <h2>{student.name}</h2>
          {/* só os Serviços Académicos editam estudantes */}
          {canManageStudents(user) && (
            <div className="actions">
              <Link className="button button--secondary" to={`/students/${student.id}/edit`}>Editar</Link>
            </div>
          )}

          <dl className="details">
            <dt>Número de estudante</dt>
            <dd>{student.number}</dd>
            <dt>Contacto institucional</dt>
            <dd>{student.email ?? '—'}</dd>
            <dt>Curso</dt>
            <dd>{student.course ?? '—'}</dd>
            <dt>Ano curricular</dt>
            <dd>{student.curricularYear}</dd>
          </dl>

          {/* S2-06: histórico académico, avisa o perfil quando há um resultado novo */}
          {/* só os Serviços Académicos registam notas; os outros só as veem */}
          <AcademicHistorySection studentId={student.id} canRegister={canManageStudents(user)} />
          {/* S2-09: perfil calculado, recarrega sozinho quando há resultados novos */}
          <ProfileSection studentId={student.id} canTakeTests={canTakeTests(user, student.id)} />
          {/* S3-04: só o próprio estudante faz os testes de nível, que substituem a autoavaliação */}
          {canTakeTests(user, student.id) && <LevelTestsSection studentId={student.id} />}
        </>
      )}
    </section>
  )
}

export default StudentDetailPage
