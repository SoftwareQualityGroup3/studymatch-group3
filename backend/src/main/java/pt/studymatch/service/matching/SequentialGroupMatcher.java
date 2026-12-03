package pt.studymatch.service.matching;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;

import pt.studymatch.exception.InvalidGroupConfigurationException;

/**
 * PROVISÓRIO: divide os estudantes por ordem de id, sem otimizar nada.
 * Existe só para a persistência e a API poderem ser usadas antes da S3-15.
 * A S3-15 substitui esta classe e a S3-13 passa a calcular os tamanhos.
 */
@Component
public class SequentialGroupMatcher implements GroupMatcher {

    private static final int MIN_SIZE = 4;
    private static final int MAX_SIZE = 5;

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

        for (int size : sizesFor(ids.size())) {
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

    // g grupos com 4g <= n <= 5g; os tamanhos diferem no máximo 1
    private List<Integer> sizesFor(int n) {
        int groupCount = (n + MAX_SIZE - 1) / MAX_SIZE;

        if (n < MIN_SIZE || groupCount * MIN_SIZE > n) {
            throw new InvalidGroupConfigurationException(n);
        }

        List<Integer> sizes = new ArrayList<>();
        for (int i = 0; i < groupCount; i++) {
            sizes.add(n / groupCount + (i < n % groupCount ? 1 : 0));
        }
        return sizes;
    }
}
