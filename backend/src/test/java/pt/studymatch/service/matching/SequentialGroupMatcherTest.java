package pt.studymatch.service.matching;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;
import java.util.stream.LongStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import pt.studymatch.exception.InvalidGroupConfigurationException;

class SequentialGroupMatcherTest {

    private final SequentialGroupMatcher matcher = new SequentialGroupMatcher();

    @Test
    void splits23StudentsInto55544() {
        List<MatchedGroup> groups = matcher.match(students(23), List.of());

        assertEquals(List.of(5, 5, 5, 4, 4),
            groups.stream().map(group -> group.studentIds().size()).toList());
        assertEquals(23, groups.stream()
            .flatMap(group -> group.studentIds().stream())
            .distinct()
            .count());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 3, 6, 7, 11})
    void rejectsImpossibleSizes(int size) {
        assertThrows(InvalidGroupConfigurationException.class,
            () -> matcher.match(students(size), List.of()));
    }

    private List<MatchingStudent> students(int count) {
        return LongStream.rangeClosed(1, count)
            .mapToObj(id -> new MatchingStudent(id, "Estudante " + id, Map.of()))
            .toList();
    }
}
