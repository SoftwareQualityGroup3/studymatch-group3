package pt.studymatch.service.matching;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static pt.studymatch.service.matching.ExampleStudents.student;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import pt.studymatch.domain.Competency;
import pt.studymatch.domain.ProfileSource;

/**
 * Regras da Troca, da Resiliência e do cold start (S3-26), com grupos pequenos
 * e resultados calculados à mão. Complementa o GroupEvaluatorTest, que tem o
 * exemplo completo do ADR-005.
 */
class GroupEvaluatorRulesTest {

    private static final double DELTA = 1e-9;

    private final GroupEvaluator evaluator = new GroupEvaluator(10, List.of());

    private static MatchingStudent one(long id, Competency competency, double level, double confidence) {
        return new MatchingStudent(id, "E" + id,
            Map.of(competency, new CompetencyLevel(level, ProfileSource.MIXED, confidence)));
    }

    private static MatchingStudent two(long id,
                                       Competency first, double firstLevel, double firstConfidence,
                                       Competency second, double secondLevel, double secondConfidence) {
        return new MatchingStudent(id, "E" + id, Map.of(
            first, new CompetencyLevel(firstLevel, ProfileSource.MIXED, firstConfidence),
            second, new CompetencyLevel(secondLevel, ProfileSource.MIXED, secondConfidence)));
    }

    // --- Troca ---

    @Test
    void trocaUsesTheSmallerConfidenceOfEachRelation() {
        // A ajuda B em Programação (14 - 10 = 4; confianças 0,9 e 0,6: vale 0,6)
        // B ajuda A em Matemática (12 - 6 = 6; confianças 0,7 e 0,8: vale 0,7)
        MatchingStudent a = two(1, Competency.PROGRAMMING, 14, 0.9, Competency.MATHEMATICS, 6, 0.8);
        MatchingStudent b = two(2, Competency.PROGRAMMING, 10, 0.6, Competency.MATHEMATICS, 12, 0.7);

        // cada um: min(ensina, aprende) = min(0,6; 0,7) = 0,6
        assertEquals(0.6, evaluator.troca(List.of(a, b)), DELTA);
    }

    @Test
    void trocaOfAPairWhereOneOnlyLearnsAndTheOtherOnlyTeachesIsZero() {
        MatchingStudent learner = one(1, Competency.PROGRAMMING, 8, 0.8);
        MatchingStudent teacher = one(2, Competency.PROGRAMMING, 14, 0.8);

        assertEquals(0, evaluator.troca(List.of(learner, teacher)), DELTA);
    }

    @Test
    void memberWhoOnlyLearnsIsZeroButStillCountsInTheAverage() {
        MatchingStudent a = two(1, Competency.PROGRAMMING, 14, 0.8, Competency.MATHEMATICS, 6, 0.8);
        MatchingStudent b = two(2, Competency.PROGRAMMING, 10, 0.8, Competency.MATHEMATICS, 12, 0.8);
        // C só aprende com A (14 - 11 = 3) e não ensina ninguém: vale 0
        MatchingStudent c = one(3, Competency.PROGRAMMING, 11, 0.8);

        // A e B valem 0,8 cada; C vale 0; a média é sobre os 3 membros com evidência
        assertEquals(1.6 / 3, evaluator.troca(List.of(a, b, c)), DELTA);
    }

    // --- Resiliência ---

    @Test
    void resilienceOfACompetencyIsZeroOneHalfOrOneForZeroOneOrTwoStrongMembers() {
        MatchingStudent strong1 = one(1, Competency.PROGRAMMING, 18, 0.5);
        MatchingStudent strong2 = one(2, Competency.PROGRAMMING, 15, 0.5);
        MatchingStudent strong3 = one(3, Competency.PROGRAMMING, 13, 0.5);
        MatchingStudent weak = one(4, Competency.PROGRAMMING, 6, 0.5);

        // só 1 das 4 competências tem membros fortes: o valor da competência divide por 4
        assertEquals(0.0 / 4, evaluator.resiliencia(List.of(weak, weak)), DELTA);
        assertEquals(0.5 / 4, evaluator.resiliencia(List.of(strong1, weak)), DELTA);
        assertEquals(1.0 / 4, evaluator.resiliencia(List.of(strong1, strong2, weak)), DELTA);
        // com 3 fortes continua a valer 1 (não passa disso)
        assertEquals(1.0 / 4, evaluator.resiliencia(List.of(strong1, strong2, strong3, weak)), DELTA);
    }

    @Test
    void resilienceAveragesTheFourCompetencies() {
        // Programação com 2 fortes (1), Matemática com 1 (0,5), Bases de Dados e Eng. de Software com 0
        MatchingStudent a = two(1, Competency.PROGRAMMING, 16, 0.5, Competency.MATHEMATICS, 15, 0.5);
        MatchingStudent b = one(2, Competency.PROGRAMMING, 14, 0.5);

        assertEquals((1 + 0.5 + 0 + 0) / 4, evaluator.resiliencia(List.of(a, b)), DELTA);
    }

    @Test
    void allFourCompetenciesWithTwoStrongMembersGivesOne() {
        Map<Competency, CompetencyLevel> strong = Map.of(
            Competency.PROGRAMMING, new CompetencyLevel(15, ProfileSource.MIXED, 0.5),
            Competency.MATHEMATICS, new CompetencyLevel(15, ProfileSource.MIXED, 0.5),
            Competency.DATABASES, new CompetencyLevel(15, ProfileSource.MIXED, 0.5),
            Competency.SOFTWARE_ENGINEERING, new CompetencyLevel(15, ProfileSource.MIXED, 0.5));

        List<MatchingStudent> group = List.of(
            new MatchingStudent(1L, "A", strong), new MatchingStudent(2L, "B", strong));

        assertEquals(1.0, evaluator.resiliencia(group), DELTA);
    }

    @Test
    void strongNeedsLevelOfAtLeast12AndConfidenceOfAtLeastPointFour() {
        double level = MatchingRules.STRONG_LEVEL;
        double confidence = MatchingRules.STRONG_CONFIDENCE;

        // nos limites já conta como forte (0,5 / 4)
        assertEquals(0.5 / 4,
            evaluator.resiliencia(List.of(one(1, Competency.PROGRAMMING, level, confidence))), DELTA);

        // logo abaixo de cada limite não conta
        assertEquals(0,
            evaluator.resiliencia(List.of(one(2, Competency.PROGRAMMING, level - 0.01, 0.9))), DELTA);
        assertEquals(0,
            evaluator.resiliencia(List.of(one(3, Competency.PROGRAMMING, 18, confidence - 0.01))), DELTA);
    }

    // --- Cold start: sem evidência não é o mesmo que zero ---

    @Test
    void studentWithoutEvidenceHasNoMeanLevel() {
        MatchingStudent noEvidence = new MatchingStudent(9L, "Novo", Map.of());

        assertFalse(GroupEvaluator.meanLevel(noEvidence).isPresent());
    }

    @Test
    void globalMeanIgnoresStudentsWithoutEvidence() {
        MatchingStudent a = student(1, "A", 10, 2, 10, 2, 10, 2);
        MatchingStudent b = student(2, "B", 16, 2, 16, 2, 16, 2);
        MatchingStudent noEvidence = new MatchingStudent(3L, "Novo", Map.of());

        // se o novo contasse como 0, a média seria (10 + 16 + 0) / 3
        assertEquals(13.0, GroupEvaluator.globalMean(List.of(a, b, noEvidence)), DELTA);
    }

    @Test
    void addingAStudentWithoutEvidenceDoesNotChangeTrocaOrEquilibrio() {
        MatchingStudent a = student(1, "A", 14, 2, 6, 2, 10, 2);
        MatchingStudent b = student(2, "B", 10, 2, 12, 2, 10, 2);
        MatchingStudent noEvidence = new MatchingStudent(3L, "Novo", Map.of());

        GroupEvaluator withMean = new GroupEvaluator(
            GroupEvaluator.globalMean(List.of(a, b)), List.of());

        assertEquals(withMean.troca(List.of(a, b)), withMean.troca(List.of(a, b, noEvidence)), DELTA);
        assertEquals(withMean.equilibrio(List.of(a, b)), withMean.equilibrio(List.of(a, b, noEvidence)), DELTA);
    }

    @Test
    void groupOnlyOfStudentsWithoutEvidenceHasNoResilience() {
        MatchingStudent x = new MatchingStudent(1L, "X", Map.of());
        MatchingStudent y = new MatchingStudent(2L, "Y", Map.of());

        assertEquals(0, evaluator.resiliencia(List.of(x, y)), DELTA);
    }
}
