package pt.studymatch.service.matching;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import pt.studymatch.domain.Competency;
import pt.studymatch.domain.ProfileSource;
import pt.studymatch.service.matching.GroupExplanation.Help;
import pt.studymatch.service.matching.GroupExplanation.Resilience;
import pt.studymatch.service.matching.GroupExplanation.Status;

/**
 * Testes do GroupExplainer (S3-17) com grupos pequenos e resultados conferidos à mão.
 * Complementa o GroupExplanationCoherenceTest, que confere explicações geradas pelo otimizador.
 */
class GroupExplainerTest {

    private static final Competency P = Competency.PROGRAMMING;
    private static final Competency M = Competency.MATHEMATICS;
    private static final Competency D = Competency.DATABASES;
    private static final Competency SE = Competency.SOFTWARE_ENGINEERING;

    private static CompetencyLevel level(double level, double confidence) {
        return new CompetencyLevel(level, ProfileSource.MIXED, confidence);
    }

    /** Cada argumento é uma competência, um nível e uma confiança, por esta ordem. */
    private static MatchingStudent student(long id, String name, Object... data) {
        Map<Competency, CompetencyLevel> levels = new EnumMap<>(Competency.class);
        for (int i = 0; i < data.length; i += 3) {
            levels.put((Competency) data[i], level(((Number) data[i + 1]).doubleValue(),
                ((Number) data[i + 2]).doubleValue()));
        }
        return new MatchingStudent(id, name, levels);
    }

    private static GroupExplanation explain(List<MatchingStudent> members, List<Set<Long>> previous) {
        return new GroupExplainer(previous).explain(members);
    }

    @Test
    void helpMapUsesTheHelpZoneFromTwoToEightPoints() {
        // diferenças em Programação: X-Y = 2 (entra), X-Z = 1 (não), X-W = 9 (não),
        // Z-W = 8 (entra), Y-W = 7 (entra), Z-Y = 1 (não)
        MatchingStudent x = student(1, "X", P, 10, 0.5);
        MatchingStudent y = student(2, "Y", P, 8, 0.5);
        MatchingStudent z = student(3, "Z", P, 9, 0.5);
        MatchingStudent w = student(4, "W", P, 1, 0.5);

        GroupExplanation explanation = explain(List.of(x, y, z, w), List.of());

        assertEquals(List.of(
            new Help("Z", "W", P, 8.0),
            new Help("Y", "W", P, 7.0),
            new Help("X", "Y", P, 2.0)), explanation.helpMap());
    }

    @Test
    void helpMapIsSortedByCompetencyThenPointsThenIdsWhateverTheMemberOrder() {
        // quatro relações de 4 pontos em Programação: A e B (10) ajudam C e D (6)
        MatchingStudent a = student(1, "A", P, 10, 0.5);
        MatchingStudent b = student(2, "B", P, 10, 0.5);
        MatchingStudent c = student(3, "C", P, 6, 0.5);
        MatchingStudent d = student(4, "D", P, 6, 0.5);

        List<Help> expected = List.of(
            new Help("A", "C", P, 4.0), new Help("A", "D", P, 4.0),
            new Help("B", "C", P, 4.0), new Help("B", "D", P, 4.0));

        assertEquals(expected, explain(List.of(a, b, c, d), List.of()).helpMap());
        assertEquals(expected, explain(List.of(d, c, b, a), List.of()).helpMap());
    }

    @Test
    void helpMapListsCompetenciesInTheirDeclaredOrder() {
        // 8 pontos em Matemática vêm depois de 2 pontos em Programação
        MatchingStudent a = student(1, "A", P, 10, 0.5, M, 20, 0.5);
        MatchingStudent b = student(2, "B", P, 8, 0.5, M, 12, 0.5);

        assertEquals(List.of(new Help("A", "B", P, 2.0), new Help("A", "B", M, 8.0)),
            explain(List.of(a, b), List.of()).helpMap());
    }

    @Test
    void helpMapIgnoresCompetenciesWithoutDataInEitherStudent() {
        MatchingStudent a = student(1, "A", P, 14, 0.5);
        MatchingStudent b = student(2, "B", M, 4, 0.5);

        assertTrue(explain(List.of(a, b), List.of()).helpMap().isEmpty());
    }

    @Test
    void resilienceCountsStrongMembersWithTheLevelAndConfidenceLimits() {
        // Programação: A (14; 0,9) e B (12; 0,4, mesmo no limite) são fortes
        // Matemática: só A (12; 0,4) é forte; B tem 11,9
        // Bases de Dados: ninguém, porque a confiança 0,39 fica abaixo do limite
        MatchingStudent a = student(1, "A", P, 14, 0.9, M, 12, 0.4, D, 12, 0.39);
        MatchingStudent b = student(2, "B", P, 12, 0.4, M, 11.9, 0.9, D, 20, 0.39);
        MatchingStudent c = student(3, "C", P, 5, 0.9);

        assertEquals(List.of(
            new Resilience(P, Status.GREEN, 2),
            new Resilience(M, Status.YELLOW, 1),
            new Resilience(D, Status.RED, 0),
            new Resilience(SE, Status.RED, 0)), explain(List.of(a, b, c), List.of()).resilience());
    }

    @Test
    void reasonsComeInTheFixedOrder() {
        // A ensina Programação a B e B ensina Matemática a A: todos ensinam e aprendem
        MatchingStudent a = student(1, "A", P, 14, 0.5, M, 8, 0.5);
        MatchingStudent b = student(2, "B", P, 10, 0.5, M, 12, 0.5);
        MatchingStudent gil = new MatchingStudent(3L, "Gil", Map.of());
        // A e B já estiveram juntos; Gil não esteve com nenhum dos dois
        List<Set<Long>> previous = List.of(Set.of(1L, 2L, 9L));

        GroupExplanation explanation = explain(List.of(a, b, gil), previous);

        assertEquals(List.of(
            "Todos ensinam e aprendem.",
            "Programação depende só de A.",
            "Matemática depende só de B.",
            "Ninguém no grupo é forte em Bases de Dados.",
            "Ninguém no grupo é forte em Engenharia de Software.",
            "1 estudante acolhido sem evidência.",
            "1 par já junto na geração anterior."), explanation.reasons());
        assertEquals(List.of(3L), explanation.welcomedStudents());
    }

    @Test
    void saysWhoDoesNotTeachAndWhoDoesNotLearn() {
        MatchingStudent a = student(1, "A", P, 14, 0.5);
        MatchingStudent b = student(2, "B", P, 10, 0.5);

        List<String> reasons = explain(List.of(a, b), List.of()).reasons();

        assertEquals("A não aprende com ninguém neste grupo.", reasons.get(0));
        assertEquals("B não ensina ninguém neste grupo.", reasons.get(1));
        assertFalse(reasons.contains("Todos ensinam e aprendem."));
    }

    @Test
    void withFewerThanTwoMembersWithEvidenceThereIsNoExchange() {
        MatchingStudent a = student(1, "A", P, 14, 0.5);
        MatchingStudent gil = new MatchingStudent(2L, "Gil", Map.of());
        MatchingStudent helena = new MatchingStudent(3L, "Helena", Map.of());

        GroupExplanation explanation = explain(List.of(a, gil, helena), List.of());

        assertEquals("Não há troca de ajuda: menos de dois membros têm evidência.", explanation.reasons().get(0));
        assertTrue(explanation.reasons().contains("2 estudantes acolhidos sem evidência."));
        assertTrue(explanation.helpMap().isEmpty());
        assertEquals(List.of(2L, 3L), explanation.welcomedStudents());
    }

    @Test
    void repetitionReasonDependsOnThePreviousGeneration() {
        List<MatchingStudent> members = List.of(
            student(1, "A", P, 14, 0.5), student(2, "B", P, 10, 0.5), student(3, "C", P, 12, 0.5));

        assertFalse(lastReason(members, List.of()).contains("geração anterior"));
        assertEquals("Nenhum par repete a geração anterior.",
            lastReason(members, List.of(Set.of(1L), Set.of(2L), Set.of(3L))));
        assertEquals("1 par já junto na geração anterior.",
            lastReason(members, List.of(Set.of(1L, 2L), Set.of(3L))));
        assertEquals("3 pares já juntos na geração anterior.",
            lastReason(members, List.of(Set.of(1L, 2L, 3L))));
    }

    @Test
    void resultDoesNotDependOnTheMemberOrder() {
        MatchingStudent a = student(1, "A", P, 14, 0.5, M, 8, 0.5);
        MatchingStudent b = student(2, "B", P, 10, 0.5, M, 12, 0.5);
        MatchingStudent c = student(3, "C", P, 6, 0.9, D, 18, 0.9);
        List<MatchingStudent> members = List.of(a, b, c);
        List<MatchingStudent> reversed = new ArrayList<>(members);
        Collections.reverse(reversed);

        GroupExplanation first = explain(members, List.of());
        GroupExplanation second = explain(reversed, List.of());

        assertEquals(first.helpMap(), second.helpMap());
        assertEquals(first.resilience(), second.resilience());
    }

    private static String lastReason(List<MatchingStudent> members, List<Set<Long>> previous) {
        List<String> reasons = explain(members, previous).reasons();
        return reasons.get(reasons.size() - 1);
    }
}
