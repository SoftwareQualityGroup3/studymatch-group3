package pt.studymatch.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import pt.studymatch.domain.AppUser;
import pt.studymatch.domain.GroupingContext;
import pt.studymatch.domain.Role;
import pt.studymatch.domain.Student;
import pt.studymatch.dto.GenerationResponse;
import pt.studymatch.dto.GroupMemberResponse;
import pt.studymatch.dto.GroupResponse;
import pt.studymatch.dto.MyGroupResponse;
import pt.studymatch.repository.AppUserRepository;
import pt.studymatch.repository.GroupingContextRepository;
import pt.studymatch.repository.StudentRepository;

// precisa de MySQL (DB_NAME=studymatch_test); no fim a transação é anulada.
// Não depende do algoritmo usado: continua válido quando o matcher final for ligado (S3-26).
@SpringBootTest
@Transactional
class GroupGenerationInvariantsIntegrationTest {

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

    private List<Student> saveStudents(int count) {
        return IntStream.rangeClosed(1, count)
            .mapToObj(i -> students.save(
                new Student("IT134-" + i, "Aluno IT134 " + i, null, null, 1)))
            .toList();
    }

    private Long saveContext(List<Student> eligible) {
        GroupingContext context = new GroupingContext("IT134 contexto", null);
        context.replaceEligibleStudents(new LinkedHashSet<>(eligible));
        return contexts.save(context).getId();
    }

    @Test
    void every23StudentsIsInExactlyOneGroupOfFourOrFiveAfterReloading() {
        List<Student> all = saveStudents(23);
        Long contextId = saveContext(all);

        GenerationResponse created = service.generate(contextId);
        entityManager.flush();
        entityManager.clear();

        GenerationResponse loaded = service.findById(created.id());

        List<Long> memberIds = loaded.groups().stream()
            .flatMap(group -> group.members().stream())
            .map(GroupMemberResponse::id)
            .toList();

        assertEquals(23, memberIds.size());
        assertEquals(all.stream().map(Student::getId).collect(Collectors.toSet()),
            new HashSet<>(memberIds));

        for (GroupResponse group : loaded.groups()) {
            assertTrue(group.members().size() == 4 || group.members().size() == 5,
                "grupo " + group.number() + " com " + group.members().size() + " membros");
        }

        List<Integer> numbers = loaded.groups().stream().map(GroupResponse::number).toList();
        assertEquals(IntStream.rangeClosed(1, loaded.groups().size()).boxed().toList(), numbers);
        assertFalse(loaded.strategy().isBlank());
    }

    @Test
    void studentSeesOnlyTheGroupThatContainsThem() {
        List<Student> all = saveStudents(8);
        Long contextId = saveContext(all);
        Student first = all.get(0);
        Student last = all.get(7);
        users.save(new AppUser("it134-primeiro", "hash", Role.ESTUDANTE, first));
        users.save(new AppUser("it134-ultimo", "hash", Role.ESTUDANTE, last));

        GenerationResponse generation = service.generate(contextId);
        entityManager.flush();
        entityManager.clear();

        assertOnlySeesItsOwnGroup(generation, first, "it134-primeiro");
        assertOnlySeesItsOwnGroup(generation, last, "it134-ultimo");
    }

    private void assertOnlySeesItsOwnGroup(GenerationResponse generation, Student student, String username) {
        List<MyGroupResponse> mine = service.findMyGroups(username);
        assertEquals(1, mine.size());

        // o grupo da geração onde o estudante está, para comparar com o que ele vê
        Set<String> expectedNames = generation.groups().stream()
            .filter(group -> group.members().stream()
                .anyMatch(member -> member.id().equals(student.getId())))
            .flatMap(group -> group.members().stream())
            .map(GroupMemberResponse::name)
            .collect(Collectors.toSet());

        assertEquals(expectedNames, new HashSet<>(mine.get(0).memberNames()));
        assertTrue(mine.get(0).memberNames().contains(student.getName()));
        assertEquals(generation.id(), mine.get(0).generationId());
    }

    @Test
    void studentOutsideTheContextSeesNothing() {
        List<Student> all = saveStudents(9);
        Student outsider = all.get(8);
        Long contextId = saveContext(all.subList(0, 8));
        users.save(new AppUser("it134-fora", "hash", Role.ESTUDANTE, outsider));

        service.generate(contextId);
        entityManager.flush();
        entityManager.clear();

        assertTrue(service.findMyGroups("it134-fora").isEmpty());
    }
}
