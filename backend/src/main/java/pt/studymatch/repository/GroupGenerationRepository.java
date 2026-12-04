package pt.studymatch.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import pt.studymatch.domain.GroupGeneration;

public interface GroupGenerationRepository extends JpaRepository<GroupGeneration, Long> {

    // histórico de um contexto, da mais recente para a mais antiga
    List<GroupGeneration> findByContextIdOrderByIdDesc(Long contextId);

    Optional<GroupGeneration> findFirstByContextIdOrderByIdDesc(Long contextId);
}
