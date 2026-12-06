package pt.studymatch.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

// valores esperados calculados à mão
class TestScorerTest {

    private static List<TestScorer.ChoiceItem> items(IntPredicate correct) {
        return IntStream.rangeClosed(1, 20)
            .mapToObj(level -> new TestScorer.ChoiceItem(level, correct.test(level)))
            .toList();
    }

    @Test
    void allCorrectScoresTwenty() {
        assertEquals(new BigDecimal("20.00"), TestScorer.scoreChoice(items(level -> true)));
    }

    @Test
    void nothingCorrectScoresZero() {
        assertEquals(new BigDecimal("0.00"), TestScorer.scoreChoice(items(level -> false)));
    }

    @Test
    void higherLevelsWeighMore() {
        // níveis 1..10 somam 55: 20 × 55 / 210 = 5,238
        assertEquals(new BigDecimal("5.24"), TestScorer.scoreChoice(items(level -> level <= 10)));
        // níveis 11..20 somam 155: 20 × 155 / 210 = 14,762
        assertEquals(new BigDecimal("14.76"), TestScorer.scoreChoice(items(level -> level > 10)));
    }

    @Test
    void emptyChoiceTestIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> TestScorer.scoreChoice(List.of()));
    }

    @Test
    void programmingUsesWeightsAndPassedRatio() {
        // peso 1 com 5/10 e peso 4 completo: 20 × (0,5 + 4) / 10 = 9
        List<TestScorer.ProgrammingItem> items = List.of(
            new TestScorer.ProgrammingItem(1, 5, 10),
            new TestScorer.ProgrammingItem(2, 0, 10),
            new TestScorer.ProgrammingItem(3, 0, 10),
            new TestScorer.ProgrammingItem(4, 10, 10)
        );

        assertEquals(new BigDecimal("9.00"), TestScorer.scoreProgramming(items));
    }

    @Test
    void programmingItemWithoutTestsIsRejected() {
        assertThrows(IllegalArgumentException.class,
            () -> new TestScorer.ProgrammingItem(1, 0, 0));
    }

    @Test
    void partialScoreWithSimpleLevels() {
        // níveis 1 a 4 somam 10; acertar 1 e 4 soma 5: 20 × 5 / 10 = 10
        List<TestScorer.ChoiceItem> items = List.of(
            new TestScorer.ChoiceItem(1, true),
            new TestScorer.ChoiceItem(2, false),
            new TestScorer.ChoiceItem(3, false),
            new TestScorer.ChoiceItem(4, true)
        );

        assertEquals(new BigDecimal("10.00"), TestScorer.scoreChoice(items));
    }

    @Test
    void aSingleHardItemWeighsMoreThanAnEasyOne() {
        // níveis 1 e 3 somam 4: acertar o 3 dá 20 × 3 / 4 = 15; acertar o 1 dá 20 × 1 / 4 = 5
        assertEquals(new BigDecimal("15.00"), TestScorer.scoreChoice(List.of(
            new TestScorer.ChoiceItem(1, false), new TestScorer.ChoiceItem(3, true))));
        assertEquals(new BigDecimal("5.00"), TestScorer.scoreChoice(List.of(
            new TestScorer.ChoiceItem(1, true), new TestScorer.ChoiceItem(3, false))));
    }

    @Test
    void programmingEachWeightCountsOnItsOwn() {
        // com todos os testes passados só num problema: 20 × peso / 10
        assertEquals(new BigDecimal("2.00"), programmingWithOnlyPassing(1));
        assertEquals(new BigDecimal("4.00"), programmingWithOnlyPassing(2));
        assertEquals(new BigDecimal("6.00"), programmingWithOnlyPassing(3));
        assertEquals(new BigDecimal("8.00"), programmingWithOnlyPassing(4));
    }

    @Test
    void programmingAllPassedScoresTwentyAndNoneScoresZero() {
        assertEquals(new BigDecimal("20.00"), TestScorer.scoreProgramming(List.of(
            new TestScorer.ProgrammingItem(1, 10, 10),
            new TestScorer.ProgrammingItem(2, 10, 10),
            new TestScorer.ProgrammingItem(3, 10, 10),
            new TestScorer.ProgrammingItem(4, 10, 10))));
        // um problema não submetido tem 0 testes passados e vale 0
        assertEquals(new BigDecimal("0.00"), TestScorer.scoreProgramming(List.of(
            new TestScorer.ProgrammingItem(1, 0, 10),
            new TestScorer.ProgrammingItem(2, 0, 10),
            new TestScorer.ProgrammingItem(3, 0, 10),
            new TestScorer.ProgrammingItem(4, 0, 10))));
    }

    // problema com o peso dado totalmente passado e os outros três a 0
    private static BigDecimal programmingWithOnlyPassing(int weight) {
        List<TestScorer.ProgrammingItem> items = IntStream.rangeClosed(1, 4)
            .mapToObj(w -> new TestScorer.ProgrammingItem(w, w == weight ? 10 : 0, 10))
            .toList();
        return TestScorer.scoreProgramming(items);
    }
}
