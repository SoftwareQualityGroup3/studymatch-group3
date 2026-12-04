package pt.studymatch.service.matching;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import pt.studymatch.domain.Competency;
import pt.studymatch.domain.ProfileSource;

/**
 * Invariantes, cold start e novidade do GroupOptimizer (S3-26),
 * com datasets pequenos e conferências feitas à mão.
 */
class GroupOptimizerInvariantsTest {

    /** Tamanhos válidos (4 ou 5) para vários números de estudantes. */
    private static final Map<Integer, List<Integer>> SIZES = Map.of(
        8, List.of(4, 4),
        9, List.of(5, 4),
        10, List.of(5, 5),
        12, List.of(4, 4, 4),
        13, List.of(5, 4, 4),
        17, List.of(5, 4, 4, 4),
        23, List.of(5, 5, 5, 4, 4));

    /** Os últimos {@code withoutEvidence} estudantes ficam sem evidência; os outros têm níveis variados. */
    private static List<MatchingStudent> students(int total, int withoutEvidence) {
        List<MatchingStudent> list = new ArrayList<>();
        for (int i = 1; i <= total; i++) {
            if (i > total - withoutEvidence) {
                list.add(new MatchingStudent((long) i, "E" + i, Map.of()));
            } else {
                list.add(new MatchingStudent((long) i, "E" + i, Map.of(
                    Competency.PROGRAMMING, new CompetencyLevel((i * 7) % 21, ProfileSource.MIXED, 0.5),
                    Competency.MATHEMATICS, new CompetencyLevel((i * 11) % 21, ProfileSource.MIXED, 0.5),
                    Competency.DATABASES, new CompetencyLevel((i * 5) % 21, ProfileSource.MIXED, 0.5))));
            }
        }
        return list;
    }

    private static List<Long> allIds(List<MatchedGroup> groups) {
        return groups.stream().flatMap(group -> group.studentIds().stream()).toList();
    }

    @Test
    void everyStudentIsInExactlyOneGroupAndSizesAreFourOrFive() {
        for (Map.Entry<Integer, List<Integer>> entry : SIZES.entrySet()) {
            int total = entry.getKey();
            List<MatchingStudent> students = students(total, total / 6);

            List<MatchedGroup> groups = GroupOptimizer.optimize(students, entry.getValue(), List.of());

            List<Long> ids = allIds(groups);
            Set<Long> expected = students.stream().map(MatchingStudent::id).collect(Collectors.toSet());

            assertEquals(total, ids.size(), "total de membros com " + total + " estudantes");
            assertEquals(expected, new HashSet<>(ids), "ids com " + total + " estudantes");

            List<Integer> sizes = groups.stream().map(group -> group.studentIds().size()).sorted().toList();
            assertEquals(entry.getValue().stream().sorted().toList(), sizes, "tamanhos com " + total);
            assertTrue(sizes.stream().allMatch(size -> size == 4 || size == 5), "tamanhos 4 ou 5");
        }
    }

    @Test
    void scoresAreBetween0And100() {
        List<MatchedGroup> groups = GroupOptimizer.optimize(students(23, 4), SIZES.get(23), List.of());

        for (MatchedGroup group : groups) {
            assertTrue(group.score() >= 0 && group.score() <= 100, "score " + group.score());
        }
    }

    @Test
    void welcomedStudentsNeverExceedTheLimitPerGroup() {
        int groupCount = SIZES.get(23).size();

        for (int withoutEvidence = 0; withoutEvidence <= 9; withoutEvidence++) {
            List<MatchedGroup> groups = GroupOptimizer.optimize(
                students(23, withoutEvidence), SIZES.get(23), List.of());

            int limit = (int) Math.ceil((double) withoutEvidence / groupCount);
            int welcomedTotal = 0;
            for (MatchedGroup group : groups) {
                int welcomed = group.explanation().welcomedStudents().size();
                welcomedTotal += welcomed;
                assertTrue(welcomed <= limit,
                    withoutEvidence + " sem evidência: " + welcomed + " num grupo, limite " + limit);
            }
            assertEquals(withoutEvidence, welcomedTotal, "todos os sem evidência são acolhidos");
        }
    }

    @Test
    void identicalStudentsAreSeparatedFromTheirPreviousGroupmates() {
        // 12 estudantes iguais: só a Repetição desempata
        List<MatchingStudent> students = new ArrayList<>();
        for (long id = 1; id <= 12; id++) {
            students.add(new MatchingStudent(id, "E" + id, Map.of(
                Competency.PROGRAMMING, new CompetencyLevel(10, ProfileSource.MIXED, 0.5))));
        }
        List<Set<Long>> previous = List.of(
            Set.of(1L, 2L, 3L, 4L), Set.of(5L, 6L, 7L, 8L), Set.of(9L, 10L, 11L, 12L));
        List<Integer> sizes = List.of(4, 4, 4);

        int withoutHistory = repeatedPairs(GroupOptimizer.optimize(students, sizes, List.of()), previous);
        int withHistory = repeatedPairs(GroupOptimizer.optimize(students, sizes, previous), previous);

        // com 3 grupos de 4 e 3 grupos antigos, o mínimo possível é 3 pares repetidos
        assertTrue(withHistory < withoutHistory,
            "com histórico " + withHistory + " pares repetidos, sem histórico " + withoutHistory);
        assertEquals(3, withHistory);
    }

    @Test
    void historyNeverMakesTheResultWorseOnTheExample() {
        List<MatchingStudent> students = ExampleStudents.ALL;
        List<Integer> sizes = List.of(4, 4);

        int withoutHistory = repeatedPairs(
            GroupOptimizer.optimize(students, sizes, List.of()), ExampleStudents.PREVIOUS);
        int withHistory = repeatedPairs(
            GroupOptimizer.optimize(students, sizes, ExampleStudents.PREVIOUS), ExampleStudents.PREVIOUS);

        assertTrue(withHistory <= withoutHistory,
            "com histórico " + withHistory + ", sem histórico " + withoutHistory);
    }

    /** Pares de estudantes que estavam juntos na geração anterior e continuam juntos. */
    private static int repeatedPairs(List<MatchedGroup> groups, List<Set<Long>> previous) {
        int repeated = 0;
        for (MatchedGroup group : groups) {
            List<Long> ids = group.studentIds();
            for (int a = 0; a < ids.size(); a++) {
                for (int b = a + 1; b < ids.size(); b++) {
                    Long first = ids.get(a);
                    Long second = ids.get(b);
                    if (previous.stream().anyMatch(old -> old.contains(first) && old.contains(second))) {
                        repeated++;
                    }
                }
            }
        }
        return repeated;
    }
}
