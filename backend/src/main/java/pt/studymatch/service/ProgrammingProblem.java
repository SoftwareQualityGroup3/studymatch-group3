package pt.studymatch.service;

import java.util.List;

/**
 * O que o executor precisa de saber sobre um problema de Programação.
 *
 * @param id         identificador do problema no banco
 * @param methodName método que o estudante tem de escrever na classe Solution
 * @param tests      testes ocultos; nunca são enviados ao browser
 */
public record ProgrammingProblem(String id, String methodName, List<TestCase> tests) {

    /**
     * Um teste. Os dois valores são texto.
     *
     * @param args     argumentos escritos em Java, ex.: "new int[]{1, 2}, 5"
     * @param expected resultado esperado em texto, ex.: "8" ou "[1, 2]"
     */
    public record TestCase(String args, String expected) {
    }

    public ProgrammingProblem {
        // sem testes não se consegue calcular a proporção (divisão por zero)
        if (tests == null || tests.isEmpty()) {
            throw new IllegalArgumentException("A problem needs at least one test");
        }
        // cópia que ninguém consegue alterar depois
        tests = List.copyOf(tests);
    }
}
