package pt.studymatch.service;

import java.time.Duration;
import pt.studymatch.exception.TestUnavailableException;

/**
 * Executor falso para os testes automáticos: não corre código nenhum,
 * devolve o que o teste mandar. Assim os testes não precisam do Docker.
 */
public class FakeCodeRunner implements CodeRunner {

    private boolean available = true;
    private int passedTests = 0;
    private String compilationError;

    /** Simula o Docker ligado ou desligado. */
    public void setAvailable(boolean available) {
        this.available = available;
    }

    /** Quantos testes o próximo código "passa". */
    public void setPassedTests(int passedTests) {
        this.passedTests = passedTests;
    }

    /** Simula um erro de compilação. */
    public void setCompilationError(String compilationError) {
        this.compilationError = compilationError;
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    @Override
    public ExecutionResult run(String code, ProgrammingProblem problem) {
        if (!available) {
            throw new TestUnavailableException("The programming test is not available");
        }
        // com erro de compilação nenhum teste passa
        int passed = compilationError == null ? passedTests : 0;
        return new ExecutionResult(passed, problem.tests().size(), compilationError, Duration.ZERO);
    }
}
