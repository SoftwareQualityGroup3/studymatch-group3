package pt.studymatch.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

// valores esperados calculados à mão
class ColdStartCalculatorTest {

    private final ColdStartCalculator calculator = new ColdStartCalculator();

    @Test
    void usesOnlyTheGradesWhenThereIsNoTest() {
        assertEquals(12.0, calculator.combine(12.0, null), 0.001);
    }

    @Test
    void usesOnlyTheTestWhenThereAreNoGrades() {
        assertEquals(15.0, calculator.combine(null, 15.0), 0.001);
    }

    @Test
    void mixesGradesAndTestWithSeventyThirtyWeights() {
        // 0,7 × 12 + 0,3 × 18 = 8,4 + 5,4
        assertEquals(13.8, calculator.combine(12.0, 18.0), 0.001);
    }

    @Test
    void returnsNullWhenThereIsNoEvidenceAtAll() {
        assertNull(calculator.combine(null, null));
    }

    @Test
    void aTestScoreOfZeroStillCounts() {
        // zero é um resultado, não é "sem dados": 0,7 × 10 + 0,3 × 0
        assertEquals(7.0, calculator.combine(10.0, 0.0), 0.001);
    }

    @Test
    void rejectsScoresOutOfRange() {
        assertThrows(IllegalArgumentException.class, () -> calculator.combine(21.0, null));
        assertThrows(IllegalArgumentException.class, () -> calculator.combine(null, -1.0));
    }

    @Test
    void confidenceGrowsWithTheNumberOfEvidences() {
        assertEquals(0.0, calculator.confidence(0), 0.001);
        assertEquals(0.3333, calculator.confidence(1), 0.001);
        assertEquals(0.5, calculator.confidence(2), 0.001);
        assertEquals(0.8, calculator.confidence(8), 0.001);
    }

    @Test
    void rejectsNegativeEvidenceForConfidence() {
        assertThrows(IllegalArgumentException.class, () -> calculator.confidence(-1));
    }

    @Test
    void theGradesWeighMoreThanTheTest() {
        // 0,7 × 10 + 0,3 × 20 = 13 (o exemplo da issue)
        assertEquals(13.0, calculator.combine(10.0, 20.0), 0.001);
        // trocando os valores o resultado muda: 0,7 × 20 + 0,3 × 10 = 17
        assertEquals(17.0, calculator.combine(20.0, 10.0), 0.001);
    }

    @Test
    void confidenceWithFiveEvidencesIsFiveSevenths() {
        // T = E / (E + 2) = 5 / 7
        assertEquals(0.7143, calculator.confidence(5), 0.0001);
    }
}
