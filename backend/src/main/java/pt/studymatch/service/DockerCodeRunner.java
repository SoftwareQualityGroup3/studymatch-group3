package pt.studymatch.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import pt.studymatch.exception.TestUnavailableException;

/**
 * Corre o código do estudante num contentor Docker descartável,
 * sem rede e com memória, CPU, processos e tempo limitados.
 */
@Component
public class DockerCodeRunner implements CodeRunner {

    static final int MAX_CODE_BYTES = 20_000;
    private static final int MAX_OUTPUT_BYTES = 64_000;
    private static final int MAX_ERROR_CHARS = 2_000;
    // tempo para tudo (compilar e correr); a execução tem 5 s no run.sh
    private static final Duration CONTAINER_TIMEOUT = Duration.ofSeconds(30);
    private static final Duration COMMAND_TIMEOUT = Duration.ofSeconds(10);
    // códigos de saída definidos no run.sh
    private static final int EXIT_COMPILATION_ERROR = 2;
    private static final int EXIT_WRONG_SIGNATURE = 3;
    // valor nosso para "passou o tempo"
    private static final int TIMED_OUT = -1;

    private final String docker;
    private final String image;

    // os valores por omissão podem ser mudados no application.properties
    public DockerCodeRunner(
        @Value("${studymatch.executor.docker-command:docker}") String docker,
        @Value("${studymatch.executor.image:studymatch-executor}") String image) {
        this.docker = docker;
        this.image = image;
    }

    private record Outcome(int exitCode, String output) {
    }

    /** O Docker está a correr e a imagem do executor existe? */
    @Override
    public boolean isAvailable() {
        try {
            return execute(List.of(docker, "image", "inspect", image),
                new byte[0], COMMAND_TIMEOUT).exitCode() == 0;
        } catch (TestUnavailableException e) {
            return false;
        }
    }

    @Override
    public ExecutionResult run(String code, ProgrammingProblem problem) {
        byte[] solution = code.getBytes(StandardCharsets.UTF_8);
        if (solution.length > MAX_CODE_BYTES) {
            throw new IllegalArgumentException("The code is too long");
        }

        String marker = UUID.randomUUID().toString();
        String name = "studymatch-run-" + marker;
        byte[] input = payload(solution, CodeHarness.mainSource(problem, marker));

        Instant start = Instant.now();
        Outcome outcome = execute(runCommand(name), input, CONTAINER_TIMEOUT);
        Duration elapsed = Duration.between(start, Instant.now());
        int total = problem.tests().size();

        if (outcome.exitCode() == TIMED_OUT) {
            // matar o comando não chega: o contentor tem de ser parado
            execute(List.of(docker, "kill", name), new byte[0], COMMAND_TIMEOUT);
        }
        if (outcome.exitCode() == EXIT_COMPILATION_ERROR) {
            return new ExecutionResult(0, total, shorten(outcome.output()), elapsed);
        }
        if (outcome.exitCode() == EXIT_WRONG_SIGNATURE) {
            return new ExecutionResult(0, total, "O método não tem a assinatura pedida.", elapsed);
        }
        if (!CodeHarness.started(outcome.output(), marker)) {
            if (outcome.exitCode() == TIMED_OUT) {
                return new ExecutionResult(0, total, "A compilação demorou demasiado.", elapsed);
            }
            // nem chegou a arrancar: é uma falha do Docker, não do estudante
            throw unavailable();
        }
        return new ExecutionResult(
            CodeHarness.countPassed(outcome.output(), problem, marker), total, null, elapsed);
    }

    // o comando com todos os limites de segurança
    private List<String> runCommand(String name) {
        return List.of(docker, "run", "--rm", "-i",
            "--pull", "never",                      // nunca descarregar imagens
            "--name", name,
            "--network", "none",                    // sem rede
            "--read-only",                          // ficheiros só de leitura
            "--tmpfs", "/tmp:rw,size=64m,mode=1777", // única pasta onde se escreve
            "--memory", "256m",
            "--memory-swap", "256m",
            "--cpus", "1",
            "--pids-limit", "64",                   // trava fork bombs
            "--cap-drop", "ALL",
            "--security-opt", "no-new-privileges",
            "--log-driver", "none",                 // a saída não enche o disco
            image);
    }

    // formato que o run.sh espera: tamanho, código do estudante, testes
    private static byte[] payload(byte[] solution, String main) {
        byte[] header = (solution.length + "\n").getBytes(StandardCharsets.UTF_8);
        byte[] tests = main.getBytes(StandardCharsets.UTF_8);
        byte[] all = new byte[header.length + solution.length + tests.length];
        System.arraycopy(header, 0, all, 0, header.length);
        System.arraycopy(solution, 0, all, header.length, solution.length);
        System.arraycopy(tests, 0, all, header.length + solution.length, tests.length);
        return all;
    }

    // corre um comando, envia a entrada e devolve o código de saída e o texto
    private Outcome execute(List<String> command, byte[] input, Duration timeout) {
        try {
            ProcessBuilder builder = new ProcessBuilder(command).redirectErrorStream(true);
            // desliga as sugestões que o Docker junta às mensagens
            builder.environment().put("DOCKER_CLI_HINTS", "false");
            Process process = builder.start();

            // lê a saída em paralelo, senão o processo pode ficar bloqueado
            FutureTask<String> output = new FutureTask<>(() -> readLimited(process.getInputStream()));
            Thread.ofVirtual().start(output);
            send(process, input);

            boolean finished = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
            }
            int exitCode = finished ? process.exitValue() : TIMED_OUT;
            return new Outcome(exitCode, output.get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw unavailable();
        } catch (IOException | ExecutionException | TimeoutException e) {
            // por exemplo: o comando docker não existe neste computador
            throw unavailable();
        }
    }

    private static void send(Process process, byte[] input) {
        try (OutputStream stdin = process.getOutputStream()) {
            stdin.write(input);
        } catch (IOException e) {
            // o contentor terminou antes de ler tudo; o código de saída diz porquê
        }
    }

    // guarda só o início da saída e deita fora o resto
    private static String readLimited(InputStream stream) throws IOException {
        byte[] kept = stream.readNBytes(MAX_OUTPUT_BYTES);
        stream.transferTo(OutputStream.nullOutputStream());
        return new String(kept, StandardCharsets.UTF_8);
    }

    private static String shorten(String message) {
        return message.length() <= MAX_ERROR_CHARS ? message : message.substring(0, MAX_ERROR_CHARS);
    }

    private static TestUnavailableException unavailable() {
        return new TestUnavailableException("The programming test is not available");
    }
}
