package pt.studymatch.service.matching;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import pt.studymatch.domain.Competency;
import pt.studymatch.domain.ProfileSource;
import pt.studymatch.service.matching.GroupExplanation.Help;
import pt.studymatch.service.matching.GroupExplanation.Resilience;
import pt.studymatch.service.matching.GroupExplanation.Status;

/**
 * A explicação de cada grupo tem de ser coerente com os dados dos membros e com o score (S3-26).
 * Os grupos vêm do GroupOptimizer; a explicação esperada é recalculada aqui, por força bruta,
 * a partir dos níveis dos estudantes, sem usar o GroupExplainer.
 */
class GroupExplanationCoherenceTest {

    /** Estudantes de teste: sem evidência de 6 em 6, competências em falta e confianças variadas. */
    private static List<MatchingStudent> generated(int total) {
        List<MatchingStudent> list = new ArrayList<>();
        for (int i = 1; i <= total; i++) {
            Map<Competency, CompetencyLevel> levels = new EnumMap<>(Competency.class);
            if (i % 6 != 0) {
                for (Competency competency : Competency.values()) {
                    int k = competency.ordinal();
                    if ((i + k) % 5 == 0) {
                        continue; // competência sem dados
                    }
                    double level = ((i * 37 + k * 11) % 41) / 2.0; // 0 a 20
                    double confidence = 0.2 + ((i * 13 + k * 3) % 9) / 10.0; // 0,2 a 1,0
                    levels.put(competency, new CompetencyLevel(level, ProfileSource.MIXED, confidence));
                }
            }
            list.add(new MatchingStudent((long) i, "E" + i, levels));
        }
        return list;
    }

    private static List<Set<Long>> idsByGroup(List<MatchedGroup> groups) {
        return groups.stream().map(group -> (Set<Long>) new HashSet<>(group.studentIds())).toList();
    }

    @Test
    void explanationsOfTheExampleGroupsAreCoherent() {
        List<MatchedGroup> groups = GroupOptimizer.optimize(
            ExampleStudents.ALL, GroupSizePlanner.plan(8), ExampleStudents.PREVIOUS);

        assertCoherent(groups, ExampleStudents.ALL, ExampleStudents.PREVIOUS);
    }

    @Test
    void explanationsOf23StudentsAreCoherentWithoutHistory() {
        List<MatchingStudent> students = generated(23);

        List<MatchedGroup> groups = GroupOptimizer.optimize(students, GroupSizePlanner.plan(23), List.of());

        assertCoherent(groups, students, List.of());
    }

    @Test
    void explanationsOf23StudentsAreCoherentWithAPreviousGeneration() {
        List<MatchingStudent> students = generated(23);
        List<MatchedGroup> first = GroupOptimizer.optimize(students, GroupSizePlanner.plan(23), List.of());
        List<Set<Long>> previous = idsByGroup(first);

        List<MatchedGroup> second = GroupOptimizer.optimize(students, GroupSizePlanner.plan(23), previous);

        assertCoherent(second, students, previous);
    }

    @Test
    void explanationsOfTwelveStudentsInThreeGroupsAreCoherent() {
        List<MatchingStudent> students = generated(12);

        List<MatchedGroup> groups = GroupOptimizer.optimize(students, GroupSizePlanner.plan(12), List.of());

        assertEquals(3, groups.size());
        assertCoherent(groups, students, List.of());
    }

    // --- verificação ---

    private static void assertCoherent(List<MatchedGroup> groups, List<MatchingStudent> students,
                                       List<Set<Long>> previous) {
        Map<Long, MatchingStudent> byId = new LinkedHashMap<>();
        students.forEach(student -> byId.put(student.id(), student));

        for (MatchedGroup group : groups) {
            List<MatchingStudent> members = group.studentIds().stream().map(byId::get).toList();
            assertCoherent(group, members, previous);
        }
    }

    private static void assertCoherent(MatchedGroup group, List<MatchingStudent> members,
                                       List<Set<Long>> previous) {
        GroupExplanation explanation = group.explanation();
        String where = "grupo " + group.studentIds();

        assertHelpMap(explanation, members, where);
        List<Resilience> expectedResilience = assertResilience(explanation, members, where);
        assertWelcomed(explanation, members, where);
        assertReasons(explanation, members, expectedResilience, previous, where);
        assertScoreTerms(group, explanation, expectedResilience, members, previous, where);
    }

    /** Quem ajuda quem, recalculado: diferença de 2 a 8 pontos na mesma competência. */
    private static Set<String> expectedHelp(List<MatchingStudent> members) {
        Set<String> expected = new HashSet<>();
        for (MatchingStudent high : members) {
            for (MatchingStudent low : members) {
                for (Competency competency : Competency.values()) {
                    CompetencyLevel a = high.levels().get(competency);
                    CompetencyLevel b = low.levels().get(competency);
                    if (high == low || a == null || b == null) {
                        continue;
                    }
                    double gap = a.level() - b.level();
                    if (gap >= 2 && gap <= 8) {
                        expected.add(key(high.name(), low.name(), competency, gap));
                    }
                }
            }
        }
        return expected;
    }

    private static String key(String helper, String helped, Competency competency, double points) {
        return helper + ">" + helped + ":" + competency + ":" + points;
    }

    private static void assertHelpMap(GroupExplanation explanation, List<MatchingStudent> members, String where) {
        List<String> actual = explanation.helpMap().stream()
            .map(help -> key(help.helperName(), help.helpedName(), help.competency(), help.points()))
            .toList();

        assertEquals(expectedHelp(members), new HashSet<>(actual), "mapa de ajuda, " + where);
        assertEquals(new HashSet<>(actual).size(), actual.size(), "relações repetidas, " + where);
        for (Help help : explanation.helpMap()) {
            assertFalse(help.helperName().equals(help.helpedName()), "ajuda a si próprio, " + where);
        }
    }

    private static List<Resilience> assertResilience(GroupExplanation explanation, List<MatchingStudent> members,
                                                     String where) {
        List<Resilience> expected = new ArrayList<>();
        for (Competency competency : Competency.values()) {
            int strong = 0;
            for (MatchingStudent member : members) {
                CompetencyLevel level = member.levels().get(competency);
                if (level != null && level.level() >= 12 && level.confidence() >= 0.4) {
                    strong++;
                }
            }
            expected.add(new Resilience(competency,
                strong >= 2 ? Status.GREEN : strong == 1 ? Status.YELLOW : Status.RED, strong));
        }

        assertEquals(expected, explanation.resilience(), "resiliência, " + where);
        return expected;
    }

    private static void assertWelcomed(GroupExplanation explanation, List<MatchingStudent> members, String where) {
        Set<Long> expected = members.stream()
            .filter(member -> member.levels().isEmpty())
            .map(MatchingStudent::id)
            .collect(Collectors.toSet());

        assertEquals(expected, new HashSet<>(explanation.welcomedStudents()), "acolhidos, " + where);
        assertEquals(expected.size(), explanation.welcomedStudents().size(), "acolhidos repetidos, " + where);
    }

    private static void assertReasons(GroupExplanation explanation, List<MatchingStudent> members,
                                      List<Resilience> resilience, List<Set<Long>> previous, String where) {
        List<String> reasons = explanation.reasons();

        // resiliência
        for (Resilience item : resilience) {
            String name = label(item.competency());
            assertEquals(item.status() == Status.RED,
                reasons.contains("Ninguém no grupo é forte em " + name + "."), name + " vermelho, " + where);
            if (item.status() == Status.YELLOW) {
                String only = members.stream()
                    .filter(member -> isStrong(member.levels().get(item.competency())))
                    .findFirst().orElseThrow().name();
                assertTrue(reasons.contains(name + " depende só de " + only + "."), name + " amarelo, " + where);
            }
        }

        // acolhidos
        long welcomed = members.stream().filter(member -> member.levels().isEmpty()).count();
        String welcomedReason = welcomed == 1
            ? "1 estudante acolhido sem evidência."
            : welcomed + " estudantes acolhidos sem evidência.";
        assertEquals(welcomed > 0, reasons.contains(welcomedReason), "acolhidos no texto, " + where);

        // repetição
        long repetitionReasons = reasons.stream().filter(reason -> reason.contains("geração anterior")).count();
        if (previous.isEmpty()) {
            assertEquals(0, repetitionReasons, "razão de repetição sem histórico, " + where);
        } else {
            int repeated = repeatedPairs(members, previous);
            String expected = repeated == 0
                ? "Nenhum par repete a geração anterior."
                : repeated == 1 ? "1 par já junto na geração anterior."
                    : repeated + " pares já juntos na geração anterior.";
            assertEquals(1, repetitionReasons, "uma só razão de repetição, " + where);
            assertTrue(reasons.contains(expected), "razão de repetição " + expected + ", " + where);
        }

        // troca
        List<MatchingStudent> withEvidence = members.stream().filter(member -> !member.levels().isEmpty()).toList();
        Set<String> helpers = new HashSet<>();
        Set<String> helped = new HashSet<>();
        for (String relation : expectedHelp(members)) {
            helpers.add(relation.substring(0, relation.indexOf('>')));
            helped.add(relation.substring(relation.indexOf('>') + 1, relation.indexOf(':')));
        }
        if (withEvidence.size() < 2) {
            assertTrue(reasons.contains("Não há troca de ajuda: menos de dois membros têm evidência."),
                "sem troca, " + where);
        } else {
            boolean everyone = true;
            for (MatchingStudent member : withEvidence) {
                boolean teaches = helpers.contains(member.name());
                boolean learns = helped.contains(member.name());
                assertEquals(!teaches, reasons.contains(member.name() + " não ensina ninguém neste grupo."),
                    member.name() + " não ensina, " + where);
                assertEquals(!learns, reasons.contains(member.name() + " não aprende com ninguém neste grupo."),
                    member.name() + " não aprende, " + where);
                everyone = everyone && teaches && learns;
            }
            assertEquals(everyone, reasons.contains("Todos ensinam e aprendem."), "todos ensinam e aprendem, " + where);
            assertFalse(reasons.contains("Não há troca de ajuda: menos de dois membros têm evidência."),
                "sem troca indevido, " + where);
        }
    }

    /** O score, a Troca, a Resiliência e a Repetição têm de contar a mesma história que a explicação. */
    private static void assertScoreTerms(MatchedGroup group, GroupExplanation explanation, List<Resilience> resilience,
                                         List<MatchingStudent> members, List<Set<Long>> previous, String where) {
        ScoreTerms terms = group.scoreTerms();

        double sum = 0;
        for (Resilience item : resilience) {
            sum += item.status() == Status.GREEN ? 1 : item.status() == Status.YELLOW ? 0.5 : 0;
        }
        assertEquals(sum / Competency.values().length, terms.resiliencia(), 1e-9, "resiliência no score, " + where);

        if (explanation.helpMap().isEmpty()) {
            assertEquals(0.0, terms.troca(), 1e-9, "troca sem ajuda, " + where);
        }
        if (explanation.reasons().contains("Todos ensinam e aprendem.")) {
            assertTrue(terms.troca() > 0, "troca com todos a ensinar e aprender, " + where);
        }

        int pairs = members.size() * (members.size() - 1) / 2;
        double expectedRepetition = previous.isEmpty() ? 0 : (double) repeatedPairs(members, previous) / pairs;
        assertEquals(expectedRepetition, terms.repeticao(), 1e-9, "repetição no score, " + where);
    }

    private static int repeatedPairs(List<MatchingStudent> members, List<Set<Long>> previous) {
        int repeated = 0;
        for (int a = 0; a < members.size(); a++) {
            for (int b = a + 1; b < members.size(); b++) {
                Long first = members.get(a).id();
                Long second = members.get(b).id();
                if (previous.stream().anyMatch(group -> group.contains(first) && group.contains(second))) {
                    repeated++;
                }
            }
        }
        return repeated;
    }

    private static boolean isStrong(CompetencyLevel level) {
        return level != null && level.level() >= 12 && level.confidence() >= 0.4;
    }

    private static String label(Competency competency) {
        return switch (competency) {
            case PROGRAMMING -> "Programação";
            case MATHEMATICS -> "Matemática";
            case DATABASES -> "Bases de Dados";
            case SOFTWARE_ENGINEERING -> "Engenharia de Software";
        };
    }
}
