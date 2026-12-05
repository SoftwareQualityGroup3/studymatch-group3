package pt.studymatch.repository;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pt.studymatch.domain.AcademicRecord;

// repository dos registos académicos
// os métodos são gerados pelo spring só a partir do nome deles sem escrever sql
public interface AcademicRecordRepository extends JpaRepository<AcademicRecord, Long> {
    // verifica se o aluno já tem registo naquela uc e é usado para evitar duplicados
    // o underscore diz ao spring para entrar na relação (student e depois id)
    boolean existsByStudent_IdAndCourseUnit_Code(Long studentId, String courseUnitCode);

    // devolve todos os registos de um aluno
    // o entity graph carrega aluno, uc e pesos de competência na mesma query
    // sem isto cada registo gerava mais selects (N+1) ao calcular o perfil
    @EntityGraph(attributePaths = {"student", "courseUnit", "courseUnit.competencyWeights"})
    List<AcademicRecord> findByStudent_Id(Long studentId);

    // Compatibilidade com o ProfileService que chama sem underscore
    default List<AcademicRecord> findByStudentId(Long studentId) {
        return findByStudent_Id(studentId);
    }
}
