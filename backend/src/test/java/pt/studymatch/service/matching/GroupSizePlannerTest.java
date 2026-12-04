package pt.studymatch.service.matching;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import pt.studymatch.exception.InvalidGroupConfigurationException;

/** Testes do GroupSizePlanner (S3-13): tamanhos 4 ou 5, diferença máxima 1 e contagens impossíveis. */
class GroupSizePlannerTest {

    /** Os únicos números de estudantes que não se dividem em grupos de 4 ou 5. */
    private static final Set<Integer> IMPOSSIBLE = Set.of(0, 1, 2, 3, 6, 7, 11);

    static IntStream studentCounts() {
        return IntStream.rangeClosed(0, 200);
    }

    @ParameterizedTest(name = "{0} estudantes")
    @MethodSource("studentCounts")
    void everyCountIsPlannedCorrectlyOrRejected(int students) {
        if (IMPOSSIBLE.contains(students)) {
            assertThrows(InvalidGroupConfigurationException.class, () -> GroupSizePlanner.plan(students));
            return;
        }

        List<Integer> sizes = GroupSizePlanner.plan(students);

        assertEquals(students, sizes.stream().mapToInt(Integer::intValue).sum(), "soma, n = " + students);
        assertTrue(sizes.stream().allMatch(size -> size == 4 || size == 5), "só 4 ou 5, n = " + students + ": " + sizes);

        int largest = sizes.stream().mapToInt(Integer::intValue).max().orElseThrow();
        int smallest = sizes.stream().mapToInt(Integer::intValue).min().orElseThrow();
        assertTrue(largest - smallest <= 1, "diferença máxima 1, n = " + students + ": " + sizes);

        // o menor número de grupos possível, do maior para o menor
        assertEquals((int) Math.ceil(students / 5.0), sizes.size(), "número de grupos, n = " + students);
        assertEquals(sizes.stream().sorted(java.util.Comparator.reverseOrder()).toList(), sizes,
            "do maior para o menor, n = " + students);
    }

    @Test
    void impossibleCountsAreExactlyThoseWithNoNumberOfGroupsBetweenFourAndFiveEach() {
        // definição por força bruta: existe g tal que 4g <= n <= 5g
        Set<Integer> found = IntStream.rangeClosed(0, 200)
            .filter(students -> IntStream.rangeClosed(1, Math.max(1, students))
                .noneMatch(groups -> 4 * groups <= students && students <= 5 * groups))
            .boxed()
            .collect(Collectors.toSet());

        assertEquals(IMPOSSIBLE, found);
    }

    @Test
    void twentyThreeStudentsGiveFiveFiveFiveFourFourAndNeverFiveFiveFiveFiveThree() {
        List<Integer> sizes = GroupSizePlanner.plan(23);

        assertEquals(List.of(5, 5, 5, 4, 4), sizes);
        assertFalse(sizes.contains(3));
        assertFalse(sizes.equals(List.of(5, 5, 5, 5, 3)));
    }

    @Test
    void smallCountsGiveTheExpectedSizes() {
        Map<Integer, List<Integer>> expected = Map.of(
            4, List.of(4),
            5, List.of(5),
            8, List.of(4, 4),
            9, List.of(5, 4),
            10, List.of(5, 5),
            12, List.of(4, 4, 4),
            13, List.of(5, 4, 4),
            16, List.of(4, 4, 4, 4),
            17, List.of(5, 4, 4, 4));

        expected.forEach((students, sizes) -> assertEquals(sizes, GroupSizePlanner.plan(students), "n = " + students));
    }

    @Test
    void negativeCountsAreRejected() {
        assertThrows(InvalidGroupConfigurationException.class, () -> GroupSizePlanner.plan(-1));
        assertThrows(InvalidGroupConfigurationException.class, () -> GroupSizePlanner.plan(-100));
    }

    @Test
    void theErrorSaysHowManyStudentsCouldNotBeSplit() {
        InvalidGroupConfigurationException error = assertThrows(
            InvalidGroupConfigurationException.class, () -> GroupSizePlanner.plan(7));

        assertEquals("Cannot split 7 students into groups of 4 or 5", error.getMessage());
    }

    @Test
    void theReturnedListCannotBeChanged() {
        List<Integer> sizes = GroupSizePlanner.plan(8);

        assertThrows(UnsupportedOperationException.class, () -> sizes.add(4));
    }
}
