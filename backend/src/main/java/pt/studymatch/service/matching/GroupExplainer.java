package pt.studymatch.service.matching;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import pt.studymatch.domain.Competency;
import pt.studymatch.service.matching.GroupExplanation.Help;
import pt.studymatch.service.matching.GroupExplanation.Resilience;
import pt.studymatch.service.matching.GroupExplanation.Status;

/**
 * Explica porque um grupo foi formado (S3-17): mapa de ajuda, resiliência por
 * competência, razões em texto e estudantes acolhidos.
 *
 * Classe pura, sem base de dados nem Spring. Usa as mesmas regras e constantes
 * da avaliação (docs/matching-strategy.md). As razões vêm de regras fixas,
 * não de texto livre.
 */
public final class GroupExplainer {

    private final List<Set<Long>> previousGroups;

    /**
     * @param previousGroups ids por grupo da geração anterior; vazio se não existir
     */
    public GroupExplainer(List<Set<Long>> previousGroups) {
        this.previousGroups = List.copyOf(previousGroups);
    }

    public GroupExplanation explain(List<MatchingStudent> members) {
        List<Relation> relations = helpRelations(members);
        List<Resilience> resilience = resilience(members);
        List<MatchingStudent> welcomed = members.stream().filter(GroupExplainer::hasNoEvidence).toList();

        List<String> reasons = new ArrayList<>();
        reasons.addAll(exchangeReasons(members, relations));
        reasons.addAll(resilienceReasons(members, resilience));
        if (!welcomed.isEmpty()) {
            reasons.add(welcomed.size() == 1
                ? "1 estudante acolhido sem evidência."
                : welcomed.size() + " estudantes acolhidos sem evidência.");
        }
        repetitionReason(members).ifPresent(reasons::add);

        return new GroupExplanation(
            relations.stream()
                .map(relation -> new Help(
                    relation.helper().name(), relation.helped().name(), relation.competency(), relation.points()))
                .toList(),
            resilience,
            List.copyOf(reasons),
            welcomed.stream().map(MatchingStudent::id).toList());
    }

    // --- mapa de ajuda ---

    private record Relation(MatchingStudent helper, MatchingStudent helped, Competency competency, double points) {
    }

    /** Quem ajuda quem: diferença de nível dentro da zona de ajuda, como na Troca. */
    private List<Relation> helpRelations(List<MatchingStudent> members) {
        List<Relation> relations = new ArrayList<>();

        for (MatchingStudent helper : members) {
            for (MatchingStudent helped : members) {
                if (helper.id().equals(helped.id())) {
                    continue;
                }
                for (Competency competency : Competency.values()) {
                    CompetencyLevel high = helper.levels().get(competency);
                    CompetencyLevel low = helped.levels().get(competency);
                    if (high == null || low == null) {
                        continue;
                    }
                    double gap = high.level() - low.level();
                    if (gap >= MatchingRules.MIN_HELP_GAP && gap <= MatchingRules.MAX_HELP_GAP) {
                        relations.add(new Relation(helper, helped, competency, gap));
                    }
                }
            }
        }

        relations.sort(Comparator
            .comparing(Relation::competency)
            .thenComparing(Comparator.comparingDouble(Relation::points).reversed())
            .thenComparing(relation -> relation.helper().id())
            .thenComparing(relation -> relation.helped().id()));
        return relations;
    }

    // --- resiliência ---

    private List<Resilience> resilience(List<MatchingStudent> members) {
        List<Resilience> result = new ArrayList<>();
        for (Competency competency : Competency.values()) {
            int strong = strongMembers(members, competency).size();
            Status status = strong >= 2 ? Status.GREEN : strong == 1 ? Status.YELLOW : Status.RED;
            result.add(new Resilience(competency, status, strong));
        }
        return result;
    }

    private static List<MatchingStudent> strongMembers(List<MatchingStudent> members, Competency competency) {
        return members.stream()
            .filter(member -> isStrong(member.levels().get(competency)))
            .toList();
    }

    // mesma regra de membro forte da Resiliência (GroupEvaluator)
    private static boolean isStrong(CompetencyLevel level) {
        return level != null
            && level.level() >= MatchingRules.STRONG_LEVEL
            && level.confidence() >= MatchingRules.STRONG_CONFIDENCE;
    }

    // --- razões em texto ---

    private List<String> exchangeReasons(List<MatchingStudent> members, List<Relation> relations) {
        List<MatchingStudent> withEvidence = members.stream().filter(member -> !hasNoEvidence(member)).toList();
        if (withEvidence.size() < 2) {
            return List.of("Não há troca de ajuda: menos de dois membros têm evidência.");
        }

        List<String> reasons = new ArrayList<>();
        boolean everyoneTeachesAndLearns = true;
        for (MatchingStudent member : withEvidence) {
            boolean teaches = relations.stream().anyMatch(relation -> relation.helper().id().equals(member.id()));
            boolean learns = relations.stream().anyMatch(relation -> relation.helped().id().equals(member.id()));
            if (!teaches) {
                reasons.add(member.name() + " não ensina ninguém neste grupo.");
            }
            if (!learns) {
                reasons.add(member.name() + " não aprende com ninguém neste grupo.");
            }
            everyoneTeachesAndLearns = everyoneTeachesAndLearns && teaches && learns;
        }
        return everyoneTeachesAndLearns ? List.of("Todos ensinam e aprendem.") : reasons;
    }

    private List<String> resilienceReasons(List<MatchingStudent> members, List<Resilience> resilience) {
        List<String> reasons = new ArrayList<>();
        for (Resilience item : resilience) {
            String name = label(item.competency());
            if (item.status() == Status.RED) {
                reasons.add("Ninguém no grupo é forte em " + name + ".");
            } else if (item.status() == Status.YELLOW) {
                MatchingStudent only = strongMembers(members, item.competency()).get(0);
                reasons.add(name + " depende só de " + only.name() + ".");
            }
        }
        return reasons;
    }

    private Optional<String> repetitionReason(List<MatchingStudent> members) {
        if (previousGroups.isEmpty()) {
            return Optional.empty();
        }

        int repeated = 0;
        for (int a = 0; a < members.size(); a++) {
            for (int b = a + 1; b < members.size(); b++) {
                if (wereTogether(members.get(a).id(), members.get(b).id())) {
                    repeated++;
                }
            }
        }

        if (repeated == 0) {
            return Optional.of("Nenhum par repete a geração anterior.");
        }
        return Optional.of(repeated == 1
            ? "1 par já junto na geração anterior."
            : repeated + " pares já juntos na geração anterior.");
    }

    private boolean wereTogether(Long first, Long second) {
        return previousGroups.stream()
            .anyMatch(group -> group.contains(first) && group.contains(second));
    }

    private static boolean hasNoEvidence(MatchingStudent student) {
        return student.levels().isEmpty();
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
