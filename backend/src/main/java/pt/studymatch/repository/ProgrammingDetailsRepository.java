package pt.studymatch.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pt.studymatch.domain.ProgrammingDetails;

// a chave é o id da pergunta; o Spring gera o findById e o save
public interface ProgrammingDetailsRepository extends JpaRepository<ProgrammingDetails, String> {
}
