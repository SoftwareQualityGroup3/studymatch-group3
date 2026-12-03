package pt.studymatch.service.matching;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;

/**
 * PROVISÓRIO: divide os estudantes por ordem de id, sem otimizar nada.
 * Existe só para a persistência e a API poderem ser usadas antes da S3-15.
 * A S3-15 substitui esta classe.
 */
@Component
public class SequentialGroupMatcher implements GroupMatcher {

    @Override
    public String strategyName() {
        return "SEQUENTIAL_TEMPORARY";
    }

    @Override
    public List<MatchedGroup> match(List<MatchingStudent> students, List<Set<Long>> previousGroups) {
        List<Long> ids = students.stream()
            .map(MatchingStudent::id)
            .sorted(Comparator.naturalOrder())
            .toList();

        List<MatchedGroup> groups = new ArrayList<>();
        int start = 0;

        for (int size : GroupSizePlanner.plan(ids.size())) {
            groups.add(new MatchedGroup(
                List.copyOf(ids.subList(start, start + size)),
                0,
                new ScoreTerms(0, 0, 0, 0),
                new GroupExplanation(
                    List.of(),
                    List.of(),
                    List.of("Agrupamento provisório: o algoritmo de matching ainda não foi aplicado."),
                    List.of())));
            start += size;
        }

        return groups;
    }
}
