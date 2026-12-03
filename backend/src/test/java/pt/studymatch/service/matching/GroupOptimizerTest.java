package pt.studymatch.service.matching;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pt.studymatch.service.matching.ExampleStudents.ALL;
import static pt.studymatch.service.matching.ExampleStudents.PREVIOUS;
import static pt.studymatch.service.matching.ExampleStudents.student;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import pt.studymatch.exception.InvalidGroupConfigurationException;

class GroupOptimizerTest {

    // J da distribuição A da ADR (dois grupos com J = 5/9)
    private static final double J_OF_DISTRIBUTION_A = 5.0 / 9;

    @Test
    void exampleKeepsEveryStudentInExactlyOneGroup() {
        List<MatchedGroup> groups = GroupOptimizer.optimize(ALL, List.of(4, 4), PREVIOUS);

        assertEquals(List.of(4, 4), groups.stream().map(group -> group.studentIds().size()).toList());
        assertEquals(Set.of(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L), allIds(groups));
        assertEquals(8, groups.stream().mapToLong(group -> group.studentIds().size()).sum());
    }

    @Test
    void exampleIsAtLeastAsGoodAsDistributionA() {
        List<MatchedGroup> groups = GroupOptimizer.optimize(ALL, List.of(4, 4), PREVIOUS);

        assertTrue(distributionJ(ALL, groups, PREVIOUS) >= J_OF_DISTRIBUTION_A - 1e-9);
    }

    @Test
    void exampleSpreadsStudentsWithoutEvidence() {
        // Gil (7) e Helena (8) não ficam juntos: no máximo ⌈2/2⌉ = 1 por grupo
        List<MatchedGroup> groups = GroupOptimizer.optimize(ALL, List.of(4, 4), PREVIOUS);

        for (MatchedGroup group : groups) {
            assertEquals(1, group.explanation().welcomedStudents().size());
        }
    }

    @Test
    void scoreAndTermsOfEachGroupMatchTheEvaluator() {
        double globalMean = GroupEvaluator.globalMean(ALL);
        GroupEvaluator evaluator = new GroupEvaluator(globalMean, PREVIOUS);

        for (MatchedGroup group : GroupOptimizer.optimize(ALL, List.of(4, 4), PREVIOUS)) {
            GroupEvaluation expected = evaluator.evaluate(members(ALL, group));

            assertEquals(expected.score(), group.score());
            assertEquals(expected.terms(), group.scoreTerms());
        }
    }

    @Test
    void sameInputGivesSameGroupsEvenIfTheListOrderChanges() {
        List<MatchedGroup> first = GroupOptimizer.optimize(ALL, List.of(4, 4), PREVIOUS);

        List<MatchingStudent> reversed = new ArrayList<>(ALL);
        Collections.reverse(reversed);

        assertEquals(first, GroupOptimizer.optimize(ALL, List.of(4, 4), PREVIOUS));
        assertEquals(first, GroupOptimizer.optimize(reversed, List.of(4, 4), PREVIOUS));
    }

    @Test
    void groupsOf23StudentsRespectSizesAndWelcomeLimit() {
        List<MatchingStudent> students = students(23);

        List<MatchedGroup> groups = GroupOptimizer.optimize(students, List.of(5, 5, 5, 4, 4), List.of());

        assertEquals(List.of(4, 4, 5, 5, 5),
            groups.stream().map(group -> group.studentIds().size()).sorted().toList());
        assertEquals(23, groups.stream().flatMap(group -> group.studentIds().stream()).distinct().count());

        // 2 estudantes sem evidência (ids 9 e 18) e 5 grupos: no máximo 1 por grupo
        for (MatchedGroup group : groups) {
            assertTrue(group.explanation().welcomedStudents().size() <= 1);
        }
    }

    @Test
    void sizesCanBeGivenInAnyOrder() {
        List<MatchingStudent> students = students(23);

        assertEquals(
            GroupOptimizer.optimize(students, List.of(5, 5, 5, 4, 4), List.of()),
            GroupOptimizer.optimize(students, List.of(4, 5, 4, 5, 5), List.of()));
    }

    @Test
    void sizesThatDoNotAddUpToTheStudentsAreRejected() {
        assertThrows(InvalidGroupConfigurationException.class,
            () -> GroupOptimizer.optimize(ALL, List.of(4, 5), PREVIOUS));
        assertThrows(InvalidGroupConfigurationException.class,
            () -> GroupOptimizer.optimize(ALL, List.of(), PREVIOUS));
    }

    // --- auxiliares ---

    /** 23 estudantes com níveis variados; os ids 9 e 18 não têm evidência. */
    private List<MatchingStudent> students(int count) {
        Random random = new Random(7);
        List<MatchingStudent> students = new ArrayList<>();

        for (long id = 1; id <= count; id++) {
            if (id % 9 == 0) {
                students.add(new MatchingStudent(id, "S" + id, Map.of()));
            } else {
                students.add(student(id, "S" + id,
                    random.nextInt(21), 1 + random.nextInt(5),
                    random.nextInt(21), 1 + random.nextInt(5),
                    random.nextInt(21), 1 + random.nextInt(5)));
            }
        }
        return students;
    }

    private Set<Long> allIds(List<MatchedGroup> groups) {
        return groups.stream()
            .flatMap(group -> group.studentIds().stream())
            .collect(Collectors.toCollection(TreeSet::new));
    }

    private List<MatchingStudent> members(List<MatchingStudent> students, MatchedGroup group) {
        return students.stream().filter(student -> group.studentIds().contains(student.id())).toList();
    }

    private double distributionJ(List<MatchingStudent> students, List<MatchedGroup> groups,
                                 List<Set<Long>> previousGroups) {
        GroupEvaluator evaluator = new GroupEvaluator(GroupEvaluator.globalMean(students), previousGroups);

        return groups.stream()
            .mapToDouble(group -> evaluator.evaluate(members(students, group)).j())
            .average()
            .orElse(0);
    }
}
