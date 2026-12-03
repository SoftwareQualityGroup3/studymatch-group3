package pt.studymatch.service.matching;

import java.util.List;
import java.util.Set;

/** Contrato do algoritmo de matching (a implementação final é a S3-15). */
public interface GroupMatcher {

    /** Nome guardado em cada geração. */
    String strategyName();

    /**
     * @param students       estudantes elegíveis
     * @param previousGroups ids por grupo da geração anterior; vazio na primeira
     * @throws pt.studymatch.exception.InvalidGroupConfigurationException
     *         se não for possível formar grupos de 4 ou 5
     */
    List<MatchedGroup> match(List<MatchingStudent> students, List<Set<Long>> previousGroups);
}
