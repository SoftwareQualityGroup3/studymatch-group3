package pt.studymatch.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.IntStream;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import pt.studymatch.domain.AppUser;
import pt.studymatch.domain.Competency;
import pt.studymatch.domain.GroupingContext;
import pt.studymatch.domain.Role;
import pt.studymatch.domain.Student;
import pt.studymatch.dto.GenerationResponse;
import pt.studymatch.dto.GroupResponse;
import pt.studymatch.dto.MyGroupResponse;
import pt.studymatch.repository.AppUserRepository;
import pt.studymatch.repository.GroupingContextRepository;
import pt.studymatch.repository.StudentRepository;
import pt.studymatch.service.matching.TrocaJustaGroupMatcher;

// precisa de MySQL (DB_NAME=studymatch_test); no fim a transação é anulada
@SpringBootTest
@Transactional
class GroupGenerationIntegrationTest {

    @Autowired
    private GroupGenerationService service;

    @Autowired
    private StudentRepository students;

    @Autowired
    private GroupingContextRepository contexts;

    @Autowired
    private AppUserRepository users;

    @Autowired
    private EntityManager entityManager;

    @Test
    void generatesPersistsAndKeepsTheHistory() {
        List<Student> eight = IntStream.rangeClosed(1, 8)
            .mapToObj(i -> students.save(
                new Student("IT124-" + i, "Estudante " + i, null, null, 1)))
            .toList();

        GroupingContext context = new GroupingContext("IT124 contexto", null);
        context.replaceEligibleStudents(new LinkedHashSet<>(eight));
        Long contextId = contexts.save(context).getId();
        users.save(new AppUser("it124-aluno", "hash", Role.ESTUDANTE, eight.get(0)));

        GenerationResponse first = service.generate(contextId);
        entityManager.flush();
        entityManager.clear();

        GenerationResponse loaded = service.findById(first.id());
        assertEquals(first, loaded);
        assertEquals(TrocaJustaGroupMatcher.STRATEGY_NAME, loaded.strategy());
        for (GroupResponse group : loaded.groups()) {
            // a explicação é guardada com a geração e volta completa (S3-17)
            assertFalse(group.explanation().reasons().isEmpty());
            assertEquals(Competency.values().length, group.explanation().resilience().size());
        }

        GenerationResponse second = service.generate(contextId);
        entityManager.flush();
        entityManager.clear();

        assertEquals(2, service.findByContext(contextId).size());
        assertEquals(first, service.findById(first.id()));

        List<MyGroupResponse> mine = service.findMyGroups("it124-aluno");
        assertEquals(1, mine.size());
        assertEquals(second.id(), mine.get(0).generationId());
        assertEquals(4, mine.get(0).memberNames().size());
    }
}
