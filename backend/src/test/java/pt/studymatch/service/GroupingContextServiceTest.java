package pt.studymatch.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;

import pt.studymatch.domain.AppUser;
import pt.studymatch.domain.CourseUnit;
import pt.studymatch.domain.GroupingContext;
import pt.studymatch.domain.Student;
import pt.studymatch.dto.GroupingContextCreateRequest;
import pt.studymatch.dto.GroupingContextResponse;
import pt.studymatch.dto.GroupingContextStudentsRequest;
import pt.studymatch.exception.CourseUnitNotFoundException;
import pt.studymatch.exception.DuplicateGroupingContextNameException;
import pt.studymatch.exception.GroupingContextNotFoundException;
import pt.studymatch.exception.StudentNotFoundException;
import pt.studymatch.repository.AppUserRepository;
import pt.studymatch.repository.CourseUnitRepository;
import pt.studymatch.repository.GroupingContextRepository;
import pt.studymatch.repository.StudentRepository;

/**
 * Regras do serviço do contexto de agrupamento (S3-12), com os repositórios simulados.
 * O docente "prof" tem o id 7; existem os estudantes 1 a 6; o estudante 99 não existe.
 */
class GroupingContextServiceTest {

    private final GroupingContextRepository contexts = mock(GroupingContextRepository.class);
    private final StudentRepository students = mock(StudentRepository.class);
    private final CourseUnitRepository courseUnits = mock(CourseUnitRepository.class);
    private final AppUserRepository users = mock(AppUserRepository.class);

    private final GroupingContextService service =
        new GroupingContextService(contexts, students, courseUnits, users);

    @BeforeEach
    void setUp() {
        AppUser prof = mock(AppUser.class);
        when(prof.getId()).thenReturn(7L);
        when(users.findByUsername("prof")).thenReturn(Optional.of(prof));

        for (long id = 1; id <= 6; id++) {
            // o estudante é criado antes do when(): criar uma simulação dentro do thenReturn() dá erro no Mockito
            Student existing = student(id);
            when(students.findById(id)).thenReturn(Optional.of(existing));
        }

        // o que se guarda é o que volta
        when(contexts.save(any(GroupingContext.class))).thenAnswer(call -> call.getArgument(0));
    }

    private static Student student(long id) {
        Student student = mock(Student.class);
        when(student.getId()).thenReturn(id);
        return student;
    }

    private static GroupingContextCreateRequest request(String name, String courseUnitCode, Long... studentIds) {
        return new GroupingContextCreateRequest(name, courseUnitCode, List.of(studentIds));
    }

    private static List<Long> idsOf(GroupingContext context) {
        return context.getEligibleStudents().stream().map(Student::getId).sorted().toList();
    }

    // --- criar ---

    @Test
    void createsTheContextOwnedByTheCallerWithTheNameTrimmed() {
        GroupingContextResponse response = service.create(request("  Turma A  ", null, 1L, 2L, 3L, 4L), "prof");

        assertEquals("Turma A", response.name());
        assertEquals(List.of(1L, 2L, 3L, 4L), response.studentIds());
        assertNull(response.courseUnitCode());

        ArgumentCaptor<GroupingContext> saved = ArgumentCaptor.forClass(GroupingContext.class);
        verify(contexts).save(saved.capture());
        assertTrue(saved.getValue().isOwnedBy(7L));
        assertFalse(saved.getValue().isOwnedBy(8L));
        verify(contexts).existsByName("Turma A");
    }

    @Test
    void repeatedNameIsRejectedAndNothingIsSaved() {
        when(contexts.existsByName("Turma A")).thenReturn(true);

        DuplicateGroupingContextNameException error = assertThrows(
            DuplicateGroupingContextNameException.class,
            () -> service.create(request(" Turma A ", null, 1L, 2L, 3L, 4L), "prof"));

        assertEquals("Grouping context name 'Turma A' already exists", error.getMessage());
        verify(contexts, never()).save(any());
    }

    @Test
    void blankNameIsRejectedAndNothingIsSaved() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> service.create(request("   ", null, 1L, 2L, 3L, 4L), "prof"));

        assertEquals("Name is required", error.getMessage());
        verify(contexts, never()).save(any());
    }

    @Test
    void nameIsAcceptedUpTo150CharactersAndRejectedAbove() {
        GroupingContextResponse accepted = service.create(request("x".repeat(150), null, 1L, 2L, 3L, 4L), "prof");
        assertEquals(150, accepted.name().length());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> service.create(request("x".repeat(151), null, 1L, 2L, 3L, 4L), "prof"));
        assertEquals("Name must have at most 150 characters", error.getMessage());
    }

    @Test
    void emptyOrMissingStudentListIsRejected() {
        IllegalArgumentException empty = assertThrows(IllegalArgumentException.class,
            () -> service.create(request("Turma A", null), "prof"));
        IllegalArgumentException missing = assertThrows(IllegalArgumentException.class,
            () -> service.create(new GroupingContextCreateRequest("Turma A", null, null), "prof"));

        assertEquals("Student list must not be empty", empty.getMessage());
        assertEquals("Student list must not be empty", missing.getMessage());
        verify(contexts, never()).save(any());
    }

    @Test
    void repeatedStudentIdsAreRejected() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> service.create(request("Turma A", null, 1L, 2L, 2L), "prof"));

        assertEquals("Student ids must not contain repeated ids", error.getMessage());
        verify(contexts, never()).save(any());
    }

    @Test
    void unknownStudentIsRejectedAndNothingIsSaved() {
        StudentNotFoundException error = assertThrows(StudentNotFoundException.class,
            () -> service.create(request("Turma A", null, 1L, 2L, 99L), "prof"));

        assertEquals("Student with id 99 was not found", error.getMessage());
        verify(contexts, never()).save(any());
    }

    @Test
    void courseUnitCodeIsTrimmedAndFoundByCode() {
        CourseUnit unit = mock(CourseUnit.class);
        when(unit.getCode()).thenReturn("PROG");
        when(courseUnits.findById("PROG")).thenReturn(Optional.of(unit));

        GroupingContextResponse response = service.create(request("Turma A", " PROG ", 1L, 2L, 3L, 4L), "prof");

        assertEquals("PROG", response.courseUnitCode());
    }

    @Test
    void blankCourseUnitCodeMeansNoCourseUnit() {
        GroupingContextResponse response = service.create(request("Turma A", "   ", 1L, 2L, 3L, 4L), "prof");

        assertNull(response.courseUnitCode());
        verify(courseUnits, never()).findById(anyString());
    }

    @Test
    void unknownCourseUnitIsRejectedAndNothingIsSaved() {
        CourseUnitNotFoundException error = assertThrows(CourseUnitNotFoundException.class,
            () -> service.create(request("Turma A", "UCX", 1L, 2L, 3L, 4L), "prof"));

        assertEquals("Course unit with code UCX was not found", error.getMessage());
        verify(contexts, never()).save(any());
    }

    @Test
    void unknownUserCannotCreate() {
        assertThrows(AccessDeniedException.class,
            () -> service.create(request("Turma A", null, 1L, 2L, 3L, 4L), "ghost"));

        verify(contexts, never()).save(any());
    }

    // --- substituir estudantes ---

    @Test
    void replacingStudentsKeepsOnlyTheNewOnes() {
        GroupingContext context = contextWithStudents(1L, 2L, 3L, 4L);
        when(contexts.findById(5L)).thenReturn(Optional.of(context));

        GroupingContextResponse response =
            service.replaceStudents(5L, new GroupingContextStudentsRequest(List.of(3L, 4L, 5L, 6L)));

        assertEquals(List.of(3L, 4L, 5L, 6L), response.studentIds());
        assertEquals(List.of(3L, 4L, 5L, 6L), idsOf(context));
    }

    @Test
    void unknownContextCannotHaveItsStudentsReplaced() {
        GroupingContextNotFoundException error = assertThrows(GroupingContextNotFoundException.class,
            () -> service.replaceStudents(99L, new GroupingContextStudentsRequest(List.of(1L, 2L, 3L, 4L))));

        assertEquals("Grouping context with id 99 was not found", error.getMessage());
        verify(students, never()).findById(anyLong());
    }

    @Test
    void invalidStudentListsLeaveTheContextUnchanged() {
        GroupingContext context = contextWithStudents(1L, 2L, 3L, 4L);
        when(contexts.findById(5L)).thenReturn(Optional.of(context));

        assertThrows(IllegalArgumentException.class,
            () -> service.replaceStudents(5L, new GroupingContextStudentsRequest(List.of())));
        assertEquals(List.of(1L, 2L, 3L, 4L), idsOf(context));

        assertThrows(IllegalArgumentException.class,
            () -> service.replaceStudents(5L, new GroupingContextStudentsRequest(List.of(1L, 1L, 2L))));
        assertEquals(List.of(1L, 2L, 3L, 4L), idsOf(context));

        assertThrows(StudentNotFoundException.class,
            () -> service.replaceStudents(5L, new GroupingContextStudentsRequest(List.of(1L, 99L))));
        assertEquals(List.of(1L, 2L, 3L, 4L), idsOf(context));
    }

    // --- consultar ---

    @Test
    void teacherListsOnlyTheContextsHeOwns() {
        GroupingContext mine = new GroupingContext("Minha", null);
        when(contexts.findByOwnerUserId(7L)).thenReturn(List.of(mine));

        List<GroupingContextResponse> found = service.findAllOwnedBy("prof");

        assertEquals(List.of("Minha"), found.stream().map(GroupingContextResponse::name).toList());
        verify(contexts, never()).findAll();
    }

    @Test
    void unknownUserCannotListContexts() {
        assertThrows(AccessDeniedException.class, () -> service.findAllOwnedBy("ghost"));
    }

    @Test
    void findAllReturnsEveryContext() {
        when(contexts.findAll()).thenReturn(List.of(
            new GroupingContext("A", null), new GroupingContext("B", null)));

        List<String> names = service.findAll().stream().map(GroupingContextResponse::name).toList();

        assertEquals(List.of("A", "B"), names);
        verify(contexts, never()).findByOwnerUserId(any());
    }

    @Test
    void findByIdReturnsTheContextOrThrows() {
        GroupingContext context = contextWithStudents(1L, 2L);
        when(contexts.findById(5L)).thenReturn(Optional.of(context));

        assertEquals(List.of(1L, 2L), service.findById(5L).studentIds());
        assertThrows(GroupingContextNotFoundException.class, () -> service.findById(99L));
    }

    private GroupingContext contextWithStudents(Long... ids) {
        Set<Student> eligible = new LinkedHashSet<>();
        for (Long id : ids) {
            eligible.add(students.findById(id).orElseThrow());
        }
        GroupingContext context = new GroupingContext("Turma", null);
        context.replaceEligibleStudents(eligible);
        return context;
    }
}
