package pt.studymatch.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import pt.studymatch.domain.StudentGroupMember;

public interface StudentGroupMemberRepository extends JpaRepository<StudentGroupMember, Long> {

    // a presença do estudante na geração mais recente de cada contexto
    @Query("SELECT m FROM StudentGroupMember m WHERE m.student.id = :studentId "
        + "AND m.generation.id = (SELECT MAX(g.id) FROM GroupGeneration g "
        + "WHERE g.context = m.generation.context) "
        + "ORDER BY m.generation.context.id")
    List<StudentGroupMember> findInLatestGenerations(@Param("studentId") Long studentId);
}
