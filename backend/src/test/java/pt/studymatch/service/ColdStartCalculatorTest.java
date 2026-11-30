package pt.studymatch.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ColdStartCalculatorTest {

    private final ColdStartCalculator calculator =
        new ColdStartCalculator();

    @Test
    void convertsSelfAssessmentToProfileScale() {
        assertEquals(
            4.0,
            calculator.convertSelfAssessment(1),
            0.001);

        assertEquals(
            20.0,
            calculator.convertSelfAssessment(5),
            0.001);
    }

    @Test
    void returnsNullWhenThereIsNoAcademicEvidenceAndNoSelfAssessment() {
        Double result =
            calculator.calculateScore(
                null,
                0,
                null);

        assertNull(result);
    }

    @Test
    void usesOnlySelfAssessmentWhenThereIsNoAcademicEvidence() {
        Double result =
            calculator.calculateScore(
                null,
                0,
                4);

        assertEquals(
            16.0,
            result,
            0.001);
    }

    @Test
    void usesOnlyAcademicScoreWhenThereIsNoSelfAssessment() {
        Double result =
            calculator.calculateScore(
                12.0,
                2,
                null);

        assertEquals(
            12.0,
            result,
            0.001);
    }

    @Test
    void combinesAcademicScoreAndSelfAssessment() {
        Double result =
            calculator.calculateScore(
                12.0,
                1,
                4);

        // academicWeight = 1 / 1.5 = 0.6667
        // final = 0.6667 * 12 + 0.3333 * 16
        assertEquals(
            13.3333,
            result,
            0.001);
    }

    @Test
    void selfAssessmentInfluenceDecreasesWithMoreEvidence() {
        Double oneEvidence =
            calculator.calculateScore(
                12.0,
                1,
                4);

        Double threeEvidence =
            calculator.calculateScore(
                12.0,
                3,
                4);

        assertEquals(
            13.3333,
            oneEvidence,
            0.001);

        assertEquals(
            12.5714,
            threeEvidence,
            0.001);
    }

    @Test
    void rejectsInvalidSelfAssessment() {
        assertThrows(
            IllegalArgumentException.class,
            () -> calculator.convertSelfAssessment(0));

        assertThrows(
            IllegalArgumentException.class,
            () -> calculator.convertSelfAssessment(6));
    }

    @Test
    void rejectsNegativeEvidenceCount() {
        assertThrows(
            IllegalArgumentException.class,
            () -> calculator.calculateScore(
                null,
                -1,
                null));
    }

    // ---------- Combinação com o teste de nível (S3-03) ----------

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
}
