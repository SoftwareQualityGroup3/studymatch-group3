package pt.studymatch.service;

import java.time.Duration;

/**
 * Resultado de correr o código de um estudante.
 * Não leva o conteúdo dos testes ocultos, só quantos passaram.
 *
 * @param passedTests      testes que passaram
 * @param totalTests       testes que o problema tem
 * @param compilationError mensagem do compilador, ou null se compilou
 * @param executionTime    tempo que a execução demorou
 */
public record ExecutionResult(int passedTests, int totalTests,
                              String compilationError, Duration executionTime) {

    public ExecutionResult {
        // as mesmas regras que o TestScorer exige
        if (totalTests <= 0 || passedTests < 0 || passedTests > totalTests) {
            throw new IllegalArgumentException("Invalid test counts");
        }
    }
}
