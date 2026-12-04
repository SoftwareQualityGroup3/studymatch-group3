package pt.studymatch.service.matching;

import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;

/**
 * Algoritmo de matching final (ADR-005): o GroupSizePlanner calcula os tamanhos dos grupos (4 ou 5)
 * e o GroupOptimizer forma os grupos pela Troca Justa e a Resiliência, com a explicação de cada um.
 * Não tem lógica própria: só liga as duas classes puras ao contrato GroupMatcher.
 */
@Component
public class TrocaJustaGroupMatcher implements GroupMatcher {

    public static final String STRATEGY_NAME = "TROCA_JUSTA_RESILIENCIA";

    @Override
    public String strategyName() {
        return STRATEGY_NAME;
    }

    @Override
    public List<MatchedGroup> match(List<MatchingStudent> students, List<Set<Long>> previousGroups) {
        return GroupOptimizer.optimize(students, GroupSizePlanner.plan(students.size()), previousGroups);
    }
}
