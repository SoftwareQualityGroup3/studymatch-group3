package pt.studymatch.service;

import java.util.List;

/**
 * Escreve o Main.java que corre os testes e lê o que ele devolve.
 *
 * Os resultados esperados nunca entram no contentor: a comparação é feita aqui,
 * por isso o código do estudante não os consegue descobrir.
 */
final class CodeHarness {

    private CodeHarness() {
    }

    /**
     * @param marker texto aleatório no início de cada linha de resultado,
     *               para não se confundir com o que o estudante imprimir
     */
    static String mainSource(ProgrammingProblem problem, String marker) {
        StringBuilder source = new StringBuilder("""
            public class Main {
                public static void main(String[] args) {
                    java.io.PrintStream out = System.out;
                    // o que o estudante imprimir é deitado fora
                    System.setOut(new java.io.PrintStream(java.io.OutputStream.nullOutputStream()));
                    System.setErr(System.out);
                    out.println("%s START");
                    out.flush();
            """.formatted(marker));

        // um bloco por teste: se um falhar, os outros correm na mesma
        for (int i = 0; i < problem.tests().size(); i++) {
            source.append("""
                    try {
                        out.println("%s %d " + text(new Solution().%s(%s)));
                        out.flush();
                    } catch (Throwable e) {
                        // teste falhado: não escreve resultado
                    }
                """.formatted(marker, i, problem.methodName(), problem.tests().get(i).args()));
        }

        source.append("""
                }

                // converte o resultado em texto, incluindo arrays: [1, 2]
                static String text(Object value) {
                    String all = java.util.Arrays.deepToString(new Object[] {value});
                    return all.substring(1, all.length() - 1);
                }
            }
            """);
        return source.toString();
    }

    /** Verdadeiro se o programa chegou a arrancar dentro do contentor. */
    static boolean started(String output, String marker) {
        return output.lines().anyMatch((marker + " START")::equals);
    }

    /** Quantos testes devolveram o resultado esperado. */
    static int countPassed(String output, ProgrammingProblem problem, String marker) {
        List<ProgrammingProblem.TestCase> tests = problem.tests();
        int passed = 0;

        for (int i = 0; i < tests.size(); i++) {
            String prefix = marker + " " + i + " ";
            String expected = prefix + tests.get(i).expected();
            // só conta a primeira linha de cada teste
            boolean correct = output.lines()
                .filter(line -> line.startsWith(prefix))
                .findFirst()
                .map(expected::equals)
                .orElse(false);
            if (correct) {
                passed++;
            }
        }
        return passed;
    }
}
