package pt.studymatch.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pt.studymatch.domain.GroupingContext;

public interface GroupingContextRepository
    extends JpaRepository<GroupingContext, Long> {

    boolean existsByName(String name);

    // Há algum contexto deste docente que inclua este estudante?
    // O Spring constrói a consulta a partir do nome do método.
    boolean existsByOwnerUserIdAndEligibleStudentsId(Long ownerUserId, Long studentId);

    // Só os contextos criados por este docente.
    List<GroupingContext> findByOwnerUserId(Long ownerUserId);
}
