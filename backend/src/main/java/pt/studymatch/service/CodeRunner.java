package pt.studymatch.service;

/**
 * Corre código Java escrito por um estudante.
 *
 * É uma interface para se poder ter duas versões: a verdadeira, com Docker,
 * e uma falsa para os testes automáticos.
 */
public interface CodeRunner {

    /** Verdadeiro se o ambiente isolado está pronto a ser usado. */
    boolean isAvailable();

    /**
     * Compila e corre o código contra os testes do problema.
     *
     * @throws pt.studymatch.exception.TestUnavailableException se o executor não estiver disponível (503)
     */
    ExecutionResult run(String code, ProgrammingProblem problem);
}
