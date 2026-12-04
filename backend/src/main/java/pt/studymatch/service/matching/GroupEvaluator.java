package pt.studymatch.service.matching;

import java.util.Collection;
import java.util.List;
import java.util.OptionalDouble;
import java.util.Set;

import pt.studymatch.domain.Competency;

/**
 * Avalia um grupo segundo docs/matching-strategy.md (ADR-005).
 * Classe pura: sem base de dados nem Spring, e sem arredondamentos intermédios.
 */
public final class GroupEvaluator {

    private final double globalMean;
    private final List<Set<Long>> previousGroups;

    /**
     * @param globalMean     M: média dos níveis médios dos estudantes com evidência
     * @param previousGroups ids por grupo da geração anterior; vazio se não existir
     */
    public GroupEvaluator(double globalMean, List<Set<Long>> previousGroups) {
        this.globalMean = globalMean;
        this.previousGroups = List.copyOf(previousGroups);
    }

    /** Nível médio: média dos níveis não nulos; vazio se o estudante não tem evidência. */
    public static OptionalDouble meanLevel(MatchingStudent student) {
        return student.levels().values().stream()
            .mapToDouble(CompetencyLevel::level)
            .average();
    }

    /** M: média dos níveis médios dos estudantes com evidência (0 se ninguém tiver). */
    public static double globalMean(Collection<MatchingStudent> students) {
        return students.stream()
            .map(GroupEvaluator::meanLevel)
            .filter(OptionalDouble::isPresent)
            .mapToDouble(OptionalDouble::getAsDouble)
            .average()
            .orElse(0);
    }

    public GroupEvaluation evaluate(List<MatchingStudent> members) {
        double troca = troca(members);
        double resiliencia = resiliencia(members);
        double equilibrio = equilibrio(members);
        double repeticao = repeticao(members);

        double j = MatchingRules.WEIGHT_TROCA * troca
            + MatchingRules.WEIGHT_RESILIENCIA * resiliencia
            + MatchingRules.WEIGHT_EQUILIBRIO * equilibrio
            - MatchingRules.PENALTY_REPETICAO * repeticao;

        return new GroupEvaluation(new ScoreTerms(troca, resiliencia, equilibrio, repeticao), j, score(j));
    }

    /** 100 × max(0, J), arredondado ao inteiro (0,5 para cima). */
    static int score(double j) {
        // o 1e-9 evita que o erro de vírgula flutuante estrague um x,5 exato
        return (int) Math.floor(100 * Math.max(0, j) + 0.5 + 1e-9);
    }

    // --- Troca (secção 2) ---

    double troca(List<MatchingStudent> members) {
        double sum = 0;
        int withEvidence = 0;

        for (MatchingStudent student : members) {
            if (student.levels().isEmpty()) {
                continue; // sem evidência: não entra na média
            }
            withEvidence++;
            sum += Math.min(teaches(student, members), learns(student, members));
        }

        return withEvidence == 0 ? 0 : sum / withEvidence;
    }

    /** Maior valor das relações em que {@code student} ajuda um colega. */
    private double teaches(MatchingStudent student, List<MatchingStudent> members) {
        return bestHelp(student, members, true);
    }

    /** Maior valor das relações em que um colega ajuda {@code student}. */
    private double learns(MatchingStudent student, List<MatchingStudent> members) {
        return bestHelp(student, members, false);
    }

    private double bestHelp(MatchingStudent student, List<MatchingStudent> members, boolean asHelper) {
        double best = 0;

        for (MatchingStudent other : members) {
            if (other.id().equals(student.id())) {
                continue;
            }
            for (Competency competency : Competency.values()) {
                CompetencyLevel mine = student.levels().get(competency);
                CompetencyLevel theirs = other.levels().get(competency);
                if (mine == null || theirs == null) {
                    continue;
                }
                double gap = asHelper ? mine.level() - theirs.level() : theirs.level() - mine.level();
                if (gap >= MatchingRules.MIN_HELP_GAP && gap <= MatchingRules.MAX_HELP_GAP) {
                    best = Math.max(best, Math.min(mine.confidence(), theirs.confidence()));
                }
            }
        }
        return best;
    }

    // --- Resiliência (secção 3) ---

    double resiliencia(List<MatchingStudent> members) {
        double sum = 0;

        for (Competency competency : Competency.values()) {
            long strong = members.stream()
                .map(member -> member.levels().get(competency))
                .filter(level -> level != null
                    && level.level() >= MatchingRules.STRONG_LEVEL
                    && level.confidence() >= MatchingRules.STRONG_CONFIDENCE)
                .count();
            sum += strong >= 2 ? 1 : strong == 1 ? 0.5 : 0;
        }

        return sum / Competency.values().length;
    }

    // --- Equilíbrio (secção 5) ---

    double equilibrio(List<MatchingStudent> members) {
        double groupMean = members.stream()
            .map(GroupEvaluator::meanLevel)
            .filter(OptionalDouble::isPresent)
            .mapToDouble(OptionalDouble::getAsDouble)
            .average()
            .orElse(Double.NaN);

        if (Double.isNaN(groupMean)) {
            return 0; // nenhum membro com evidência
        }
        return Math.max(0, 1 - Math.abs(groupMean - globalMean) / MatchingRules.BALANCE_SCALE);
    }

    // --- Repetição (secção 6) ---

    double repeticao(List<MatchingStudent> members) {
        if (previousGroups.isEmpty() || members.size() < 2) {
            return 0;
        }

        int pairs = 0;
        int repeated = 0;

        for (int a = 0; a < members.size(); a++) {
            for (int b = a + 1; b < members.size(); b++) {
                pairs++;
                if (wereTogether(members.get(a).id(), members.get(b).id())) {
                    repeated++;
                }
            }
        }
        return (double) repeated / pairs;
    }

    private boolean wereTogether(Long first, Long second) {
        return previousGroups.stream()
            .anyMatch(group -> group.contains(first) && group.contains(second));
    }
}
