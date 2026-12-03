package pt.studymatch.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.LongStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import pt.studymatch.domain.Competency;
import pt.studymatch.domain.GroupGeneration;
import pt.studymatch.domain.GroupingContext;
import pt.studymatch.domain.Student;
import pt.studymatch.domain.StudentProfile;
import pt.studymatch.exception.GroupingContextNotFoundException;
import pt.studymatch.exception.InvalidGroupConfigurationException;
import pt.studymatch.repository.AppUserRepository;
import pt.studymatch.repository.GroupGenerationRepository;
import pt.studymatch.repository.GroupingContextRepository;
import pt.studymatch.repository.StudentGroupMemberRepository;
import pt.studymatch.service.matching.GroupMatcher;
import tools.jackson.databind.json.JsonMapper;

class GroupGenerationServiceTest {

    private final GroupingContextRepository contexts = mock(GroupingContextRepository.class);
    private final GroupGenerationRepository generations = mock(GroupGenerationRepository.class);
    private final ProfileService profiles = mock(ProfileService.class);
    private final GroupMatcher matcher = mock(GroupMatcher.class);

    private final GroupGenerationService service = new GroupGenerationService(
        contexts,
        generations,
        mock(StudentGroupMemberRepository.class),
        mock(AppUserRepository.class),
        profiles,
        matcher,
        JsonMapper.builder().build());

    private final List<Student> students = LongStream.rangeClosed(1, 4)
        .mapToObj(this::student)
        .toList();

    @BeforeEach
    void setUp() {
        GroupingContext context = new GroupingContext("Contexto", null);
        context.replaceEligibleStudents(new LinkedHashSet<>(students));

        when(contexts.findById(1L)).thenReturn(Optional.of(context));
        when(profiles.getProfileForStudent(any()))
            .thenReturn(new StudentProfile(new EnumMap<>(Competency.class)));
        when(matcher.strategyName()).thenReturn("TEST");
    }

    @Test
    void passesThePreviousGenerationToTheMatcher() {
        GroupGeneration previous = new GroupGeneration(new GroupingContext("Antes", null), "TEST");
        previous.addGroup(1, 0, "{}", students);
        when(generations.findFirstByContextIdOrderByIdDesc(1L)).thenReturn(Optional.of(previous));
        when(matcher.match(anyList(), anyList()))
            .thenThrow(new InvalidGroupConfigurationException(4));

        assertThrows(InvalidGroupConfigurationException.class, () -> service.generate(1L));

        verify(matcher).match(anyList(),
            eq(List.of(Set.of(1L, 2L, 3L, 4L))));
    }

    @Test
    void impossibleConfigurationSavesNothing() {
        when(matcher.match(anyList(), anyList()))
            .thenThrow(new InvalidGroupConfigurationException(4));

        assertThrows(InvalidGroupConfigurationException.class, () -> service.generate(1L));

        verify(generations, never()).save(any());
    }

    @Test
    void unknownContextThrows() {
        assertThrows(GroupingContextNotFoundException.class, () -> service.generate(99L));
    }

    private Student student(long id) {
        Student student = mock(Student.class);
        when(student.getId()).thenReturn(id);
        when(student.getName()).thenReturn("Estudante " + id);
        return student;
    }
}
