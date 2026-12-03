package pt.studymatch.service.matching;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import pt.studymatch.exception.InvalidGroupConfigurationException;

/**
 * Forma os grupos a partir dos tamanhos já calculados: distribuição inicial em ziguezag
 * e melhoria por trocas de estudantes entre grupos (ADR-005).
 * Classe pura e determinística: a mesma entrada dá sempre os mesmos grupos
 * (os desempates são feitos pelo id do estudante).
 */
public final class GroupOptimizer {

    private static final double MIN_GAIN = 1e-12;
    private static final int MAX_PASSES = 1000;

    private final GroupEvaluator evaluator;
    private final int welcomedLimit;
    private final List<MatchingStudent> students;
    private final List<Integer> sizes;

    private GroupOptimizer(List<MatchingStudent> students, List<Integer> sizes, List<Set<Long>> previousGroups) {
        this.students = students.stream().sorted(Comparator.comparing(MatchingStudent::id)).toList();
        this.sizes = sizes.stream().sorted(Comparator.reverseOrder()).toList();
        this.evaluator = new GroupEvaluator(GroupEvaluator.globalMean(this.students), previousGroups);

        long withoutEvidence = this.students.stream().filter(GroupOptimizer::hasNoEvidence).count();
        this.welcomedLimit = (int) Math.ceil((double) withoutEvidence / this.sizes.size());
    }

    /**
     * @param sizes tamanhos dos grupos (de GroupSizePlanner); a soma tem de ser o número de estudantes
     */
    public static List<MatchedGroup> optimize(List<MatchingStudent> students,
                                              List<Integer> sizes,
                                              List<Set<Long>> previousGroups) {
        int total = sizes.stream().mapToInt(Integer::intValue).sum();
        if (sizes.isEmpty() || total != students.size()) {
            throw new InvalidGroupConfigurationException(students.size());
        }
        return new GroupOptimizer(students, sizes, previousGroups).run();
    }

    private List<MatchedGroup> run() {
        List<List<MatchingStudent>> groups = initialDistribution();
        improve(groups);
        return toResult(groups);
    }

    // --- distribuição inicial ---

    /** Sem evidência: espalhados pelos grupos. Os restantes: por nível médio, em ziguezag. */
    List<List<MatchingStudent>> initialDistribution() {
        List<List<MatchingStudent>> groups = new ArrayList<>();
        for (int i = 0; i < sizes.size(); i++) {
            groups.add(new ArrayList<>());
        }

        int next = 0;
        for (MatchingStudent student : students) {
            if (hasNoEvidence(student)) {
                groups.get(next % groups.size()).add(student);
                next++;
            }
        }

        List<MatchingStudent> byLevel = students.stream()
            .filter(student -> !hasNoEvidence(student))
            .sorted(Comparator
                .comparingDouble((MatchingStudent student) -> GroupEvaluator.meanLevel(student).orElse(0))
                .reversed()
                .thenComparing(MatchingStudent::id))
            .toList();

        // ziguezag: 0, 1, ..., g-1, g-1, ..., 1, 0, 0, 1, ...; salta os grupos já cheios
        int position = 0;
        for (MatchingStudent student : byLevel) {
            int group = zigzagGroup(position, groups.size());
            while (groups.get(group).size() >= sizes.get(group)) {
                position++;
                group = zigzagGroup(position, groups.size());
            }
            groups.get(group).add(student);
            position++;
        }
        return groups;
    }

    private static int zigzagGroup(int position, int groupCount) {
        int round = position / groupCount;
        int offset = position % groupCount;
        return round % 2 == 0 ? offset : groupCount - 1 - offset;
    }

    // --- melhoria por trocas ---

    private void improve(List<List<MatchingStudent>> groups) {
        for (int pass = 0; pass < MAX_PASSES; pass++) {
            if (!applyBestSwap(groups)) {
                return;
            }
        }
    }

    /** Procura a troca que mais aumenta J; devolve false se nenhuma melhorar. */
    private boolean applyBestSwap(List<List<MatchingStudent>> groups) {
        double bestGain = MIN_GAIN;
        int bestA = -1;
        int bestB = -1;
        int bestX = -1;
        int bestY = -1;

        for (int a = 0; a < groups.size(); a++) {
            for (int b = a + 1; b < groups.size(); b++) {
                double before = evaluator.evaluate(groups.get(a)).j() + evaluator.evaluate(groups.get(b)).j();

                for (int x = 0; x < groups.get(a).size(); x++) {
                    for (int y = 0; y < groups.get(b).size(); y++) {
                        List<MatchingStudent> newA = swapped(groups.get(a), x, groups.get(b).get(y));
                        List<MatchingStudent> newB = swapped(groups.get(b), y, groups.get(a).get(x));

                        if (welcomed(newA) > welcomedLimit || welcomed(newB) > welcomedLimit) {
                            continue;
                        }

                        double gain = evaluator.evaluate(newA).j() + evaluator.evaluate(newB).j() - before;
                        if (gain > bestGain) {
                            bestGain = gain;
                            bestA = a;
                            bestB = b;
                            bestX = x;
                            bestY = y;
                        }
                    }
                }
            }
        }

        if (bestA < 0) {
            return false;
        }

        MatchingStudent fromA = groups.get(bestA).get(bestX);
        groups.get(bestA).set(bestX, groups.get(bestB).get(bestY));
        groups.get(bestB).set(bestY, fromA);
        return true;
    }

    private static List<MatchingStudent> swapped(List<MatchingStudent> group, int index, MatchingStudent replacement) {
        List<MatchingStudent> copy = new ArrayList<>(group);
        copy.set(index, replacement);
        return copy;
    }

    // --- resultado ---

    private List<MatchedGroup> toResult(List<List<MatchingStudent>> groups) {
        return groups.stream()
            .map(group -> group.stream().sorted(Comparator.comparing(MatchingStudent::id)).toList())
            .sorted(Comparator.comparing((List<MatchingStudent> group) -> group.get(0).id()))
            .map(this::toMatchedGroup)
            .toList();
    }

    private MatchedGroup toMatchedGroup(List<MatchingStudent> group) {
        GroupEvaluation evaluation = evaluator.evaluate(group);

        List<Long> welcomedIds = group.stream()
            .filter(GroupOptimizer::hasNoEvidence)
            .map(MatchingStudent::id)
            .toList();

        return new MatchedGroup(
            group.stream().map(MatchingStudent::id).toList(),
            evaluation.score(),
            evaluation.terms(),
            // o conteúdo completo da explicação é a S3-17
            new GroupExplanation(List.of(), List.of(), List.of(), welcomedIds));
    }

    private static boolean hasNoEvidence(MatchingStudent student) {
        return student.levels().isEmpty();
    }

    private static long welcomed(List<MatchingStudent> group) {
        return group.stream().filter(GroupOptimizer::hasNoEvidence).count();
    }
}
