package pt.studymatch.repository;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pt.studymatch.domain.Competency;
import pt.studymatch.domain.TestSession;

public interface TestSessionRepository extends JpaRepository<TestSession, Long> {

    // Há no máximo uma sessão por estudante e competência.
    Optional<TestSession> findByStudentIdAndCompetency(Long studentId, Competency competency);

    // Igual, mas bloqueia a sessão até ao fim da transação: duas submissões
    // ao mesmo tempo não podem avaliar o mesmo problema duas vezes.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM TestSession s WHERE s.student.id = :studentId AND s.competency = :competency")
    Optional<TestSession> findForUpdate(@Param("studentId") Long studentId,
                                        @Param("competency") Competency competency);

    // Para listar os resultados de um estudante.
    List<TestSession> findByStudentId(Long studentId);
}
