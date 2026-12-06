package pt.studymatch.service.matching;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.LongStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import pt.studymatch.domain.Competency;
import pt.studymatch.domain.ProfileSource;
import pt.studymatch.exception.InvalidGroupConfigurationException;

class TrocaJustaGroupMatcherTest {

    private final TrocaJustaGroupMatcher matcher = new TrocaJustaGroupMatcher();

    @Test
    void hasTheStrategyNameStoredInEachGeneration() {
        assertEquals("TROCA_JUSTA_RESILIENCIA", matcher.strategyName());
    }

    @Test
    void splits23StudentsInto55544() {
        List<MatchedGroup> groups = matcher.match(students(23), List.of());

        assertEquals(List.of(4, 4, 5, 5, 5),
            groups.stream().map(group -> group.studentIds().size()).sorted().toList());
        assertEquals(23, groups.stream()
            .flatMap(group -> group.studentIds().stream())
            .distinct()
            .count());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 6, 7, 11})
    void rejectsImpossibleSizes(int size) {
        assertThrows(InvalidGroupConfigurationException.class,
            () -> matcher.match(students(size), List.of()));
    }

    @ParameterizedTest
    @ValueSource(ints = {4, 5, 8, 9, 10, 12, 13})
    void acceptsEveryPossibleSize(int size) {
        List<MatchedGroup> groups = matcher.match(students(size), List.of());

        assertEquals(size, groups.stream().mapToInt(group -> group.studentIds().size()).sum());
    }

    @Test
    void usesThePlannerAndTheOptimizer() {
        List<MatchingStudent> students = ExampleStudents.ALL;

        assertEquals(
            GroupOptimizer.optimize(students, GroupSizePlanner.plan(students.size()), List.of()),
            matcher.match(students, List.of()));
    }

    @Test
    void passesTheStudentsOfThePreviousGenerationToTheOptimizer() {
        List<MatchingStudent> students = ExampleStudents.ALL;
        List<Set<Long>> previous = ExampleStudents.PREVIOUS;

        assertEquals(
            GroupOptimizer.optimize(students, GroupSizePlanner.plan(students.size()), previous),
            matcher.match(students, previous));
    }

    @Test
    void everyGroupComesWithItsExplanation() {
        List<MatchedGroup> groups = matcher.match(ExampleStudents.ALL, List.of());

        for (MatchedGroup group : groups) {
            // já não é a explicação provisória: tem a resiliência das 4 competências e razões
            assertEquals(Competency.values().length, group.explanation().resilience().size());
            assertFalse(group.explanation().reasons().isEmpty());
        }
    }

    private List<MatchingStudent> students(int count) {
        return LongStream.rangeClosed(1, count)
            .mapToObj(id -> new MatchingStudent(id, "Estudante " + id, Map.of(
                Competency.PROGRAMMING,
                new CompetencyLevel((id * 7) % 21, ProfileSource.MIXED, 0.5))))
            .toList();
    }
}
