package pt.studymatch.service.matching;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static pt.studymatch.service.matching.ExampleStudents.ALL;
import static pt.studymatch.service.matching.ExampleStudents.ANA;
import static pt.studymatch.service.matching.ExampleStudents.BRUNO;
import static pt.studymatch.service.matching.ExampleStudents.CARLA;
import static pt.studymatch.service.matching.ExampleStudents.DIOGO;
import static pt.studymatch.service.matching.ExampleStudents.EVA;
import static pt.studymatch.service.matching.ExampleStudents.FILIPE;
import static pt.studymatch.service.matching.ExampleStudents.GIL;
import static pt.studymatch.service.matching.ExampleStudents.HELENA;
import static pt.studymatch.service.matching.ExampleStudents.PREVIOUS;
import static pt.studymatch.service.matching.ExampleStudents.level;
import static pt.studymatch.service.matching.ExampleStudents.student;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import pt.studymatch.domain.Competency;

/** Valores calculados à mão em docs/matching-strategy.md, secção 9. */
class GroupEvaluatorTest {

    private static final double DELTA = 1e-9;

    private final double globalMean = GroupEvaluator.globalMean(ALL);
    private final GroupEvaluator evaluator = new GroupEvaluator(globalMean, PREVIOUS);

    @Test
    void globalMeanIs211Over18() {
        assertEquals(211.0 / 18, globalMean, DELTA);
    }

    @Test
    void distributionAFirstGroup() {
        GroupEvaluation result = evaluator.evaluate(List.of(ANA, BRUNO, CARLA, GIL));

        assertEquals(0.5, result.terms().troca(), DELTA);
        assertEquals(0.625, result.terms().resiliencia(), DELTA);
        assertEquals(133.0 / 144, result.terms().equilibrio(), DELTA);
        assertEquals(2.0 / 6, result.terms().repeticao(), DELTA);
        assertEquals(5.0 / 9, result.j(), DELTA);
        assertEquals(56, result.score());
    }

    @Test
    void distributionASecondGroup() {
        GroupEvaluation result = evaluator.evaluate(List.of(DIOGO, EVA, FILIPE, HELENA));

        assertEquals(0.5, result.terms().troca(), DELTA);
        assertEquals(0.625, result.terms().resiliencia(), DELTA);
        assertEquals(133.0 / 144, result.terms().equilibrio(), DELTA);
        assertEquals(2.0 / 6, result.terms().repeticao(), DELTA);
        assertEquals(5.0 / 9, result.j(), DELTA);
        assertEquals(56, result.score());
    }

    @Test
    void distributionBFirstGroupRepeatsThePreviousOne() {
        GroupEvaluation result = evaluator.evaluate(List.of(ANA, DIOGO, EVA, GIL));

        assertEquals(1.0 / 3, result.terms().troca(), DELTA);
        assertEquals(0.625, result.terms().resiliencia(), DELTA);
        assertEquals(139.0 / 144, result.terms().equilibrio(), DELTA);
        assertEquals(1.0, result.terms().repeticao(), DELTA);
        assertEquals(25.0 / 72, result.j(), DELTA);
        assertEquals(35, result.score());
    }

    @Test
    void distributionBSecondGroupRepeatsThePreviousOne() {
        GroupEvaluation result = evaluator.evaluate(List.of(BRUNO, CARLA, FILIPE, HELENA));

        assertEquals(4.0 / 9, result.terms().troca(), DELTA);
        assertEquals(0.5, result.terms().resiliencia(), DELTA);
        assertEquals(139.0 / 144, result.terms().equilibrio(), DELTA);
        assertEquals(1.0, result.terms().repeticao(), DELTA);
        assertEquals(263.0 / 720, result.j(), DELTA);
        assertEquals(37, result.score());
    }

    @Test
    void studentWhoOnlyTeachesHasNoTroca() {
        // Diogo ajuda Eva em Programação (15 - 9 = 6), mas ninguém o ajuda a ele
        GroupEvaluator noHistory = new GroupEvaluator(globalMean, List.of());
        double troca = noHistory.troca(List.of(DIOGO, EVA));

        // só Eva tem Troca: ela ajuda o Diogo em Matemática? 16 - 7 = 9, fora da zona
        assertEquals(0, troca, DELTA);
    }

    @Test
    void helpGapOfOneAndNineDoNotCount() {
        MatchingStudent a = student(10, "A", 10, 2, 0, 2, 0, 2);
        MatchingStudent b = student(11, "B", 11, 2, 9, 2, 0, 2); // 1 em Prog.; 9 em Mat.

        assertEquals(0, new GroupEvaluator(0, List.of()).troca(List.of(a, b)), DELTA);
    }

    @Test
    void helpGapOfTwoAndEightCount() {
        // diferença 2 e 8 incluídas: A ajuda B em Prog. (2) e B ajuda A em Mat. (8)
        MatchingStudent a = student(10, "A", 12, 2, 0, 2, 0, 2);
        MatchingStudent b = student(11, "B", 10, 2, 8, 2, 0, 2);

        assertEquals(0.5, new GroupEvaluator(0, List.of()).troca(List.of(a, b)), DELTA);
    }

    @Test
    void strongMemberNeedsConfidenceOfAtLeastPointFour() {
        // Carla tem 18 em Programação mas E = 1 (T = 1/3): não conta como forte
        MatchingStudent confident = new MatchingStudent(20L, "X",
            Map.of(Competency.PROGRAMMING, level(18, 2)));
        MatchingStudent unsure = new MatchingStudent(21L, "Y",
            Map.of(Competency.PROGRAMMING, level(18, 1)));

        GroupEvaluator noHistory = new GroupEvaluator(0, List.of());

        assertEquals(0.5 / 4, noHistory.resiliencia(List.of(confident, unsure)), DELTA);
        assertEquals(0, noHistory.resiliencia(List.of(unsure)), DELTA);
    }

    @Test
    void groupWithoutEvidenceHasNoTrocaNoEquilibrio() {
        GroupEvaluator noHistory = new GroupEvaluator(globalMean, List.of());

        assertEquals(0, noHistory.troca(List.of(GIL, HELENA)), DELTA);
        assertEquals(0, noHistory.equilibrio(List.of(GIL, HELENA)), DELTA);
    }

    @Test
    void noPreviousGenerationMeansNoRepetition() {
        GroupEvaluator noHistory = new GroupEvaluator(globalMean, List.of());

        assertEquals(0, noHistory.repeticao(List.of(ANA, DIOGO, EVA, GIL)), DELTA);
    }

    @Test
    void scoreRoundsHalfUpAndNeverGoesBelowZero() {
        assertEquals(56, GroupEvaluator.score(0.555));
        assertEquals(54, GroupEvaluator.score(0.5449999));
        assertEquals(55, GroupEvaluator.score(0.545));
        assertEquals(0, GroupEvaluator.score(-0.3));
        assertEquals(100, GroupEvaluator.score(1.0));
    }

    @Test
    void previousGroupsAreOnlyUsedForPairsThatWereTogether() {
        GroupEvaluator evaluatorWithOnePair = new GroupEvaluator(globalMean, List.of(Set.of(1L, 2L)));

        // 1 par repetido (Ana–Bruno) em 6
        assertEquals(1.0 / 6, evaluatorWithOnePair.repeticao(List.of(ANA, BRUNO, CARLA, DIOGO)), DELTA);
    }
}
