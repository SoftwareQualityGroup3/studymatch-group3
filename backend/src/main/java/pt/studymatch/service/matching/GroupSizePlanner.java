package pt.studymatch.service.matching;

import java.util.ArrayList;
import java.util.List;

import pt.studymatch.exception.InvalidGroupConfigurationException;

/**
 * Transforma o número de estudantes nos tamanhos dos grupos (4 ou 5).
 *
 * Com {@code g} grupos, é preciso {@code 4g <= n <= 5g}. Usa-se o menor
 * {@code g} possível, {@code g = ceil(n / 5)}: se existir algum número de grupos
 * que sirva, este também serve, porque {@code 4g <= 4g' <= n}. Os tamanhos são
 * {@code n / g}, e os primeiros {@code n % g} grupos ficam com mais um estudante,
 * por isso diferem no máximo 1 (23 estudantes dão 5, 5, 5, 4, 4).
 *
 * Não é possível para n = 0 a 3, 6, 7 e 11; todos os outros valores funcionam.
 * Não acede à base de dados nem ao Spring.
 */
public final class GroupSizePlanner {

    public static final int MIN_SIZE = 4;
    public static final int MAX_SIZE = 5;

    private GroupSizePlanner() {
        // só tem métodos estáticos
    }

    /**
     * @param studentCount número de estudantes
     * @return tamanhos dos grupos, do maior para o menor; a soma é {@code studentCount}
     * @throws InvalidGroupConfigurationException se não for possível formar grupos de 4 ou 5
     */
    public static List<Integer> plan(int studentCount) {
        int groupCount = (studentCount + MAX_SIZE - 1) / MAX_SIZE;

        if (studentCount < MIN_SIZE || groupCount * MIN_SIZE > studentCount) {
            throw new InvalidGroupConfigurationException(studentCount);
        }

        List<Integer> sizes = new ArrayList<>();
        for (int i = 0; i < groupCount; i++) {
            sizes.add(studentCount / groupCount + (i < studentCount % groupCount ? 1 : 0));
        }
        return List.copyOf(sizes);
    }
}
