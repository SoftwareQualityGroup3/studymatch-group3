package pt.studymatch.questionbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Valida o banco de problemas de Programação (S3-08).
 * Só lê o ficheiro JSON: não precisa de Spring, de base de dados nem do Docker.
 */
class ProgrammingQuestionBankTest {

    // Máximo da coluna statement da tabela question.
    private static final int MAX_STATEMENT_LENGTH = 4000;
    private static final int MIN_HIDDEN_TESTS = 10;

    private static final List<JsonNode> PROBLEMS = new ArrayList<>();

    // Corre uma vez, antes de todos os testes.
    @BeforeAll
    static void loadFile() throws Exception {
        try (InputStream input = ProgrammingQuestionBankTest.class
            .getResourceAsStream("/question-bank/programming/programming.json")) {

            assertNotNull(input, "programming.json não encontrado");
            new ObjectMapper().readTree(input).path("problems").forEach(PROBLEMS::add);
        }
    }

    @Test
    void hasFourLevelsWithTwoVariantsEach() {
        // "nível-variante": 1-1, 1-2, 2-1, ... 4-2
        Set<String> found = new HashSet<>();
        for (JsonNode problem : PROBLEMS) {
            found.add(problem.path("level").asInt() + "-" + problem.path("variant").asInt());
        }

        assertEquals(8, PROBLEMS.size());
        assertEquals(Set.of("1-1", "1-2", "2-1", "2-2", "3-1", "3-2", "4-1", "4-2"), found);
    }

    @Test
    void everyProblemIsComplete() {
        Set<String> ids = new HashSet<>();

        for (JsonNode problem : PROBLEMS) {
            String id = problem.path("id").asText();
            assertTrue(ids.add(id), "id repetido: " + id);
            assertTrue(id.length() <= 60, "id demasiado grande: " + id);

            String statement = problem.path("statement").asText();
            assertFalse(statement.isBlank(), id + ": enunciado vazio");
            assertTrue(statement.length() <= MAX_STATEMENT_LENGTH, id + ": enunciado demasiado grande");

            // a assinatura tem de conter o método que o executor vai chamar
            String method = problem.path("methodName").asText();
            assertFalse(method.isBlank(), id + ": sem methodName");
            assertTrue(problem.path("signature").asText().contains(method + "("),
                id + ": a assinatura não tem o método " + method);

            assertTrue(problem.path("examples").size() >= 1, id + ": sem exemplos visíveis");
        }
    }

    @Test
    void everyProblemHasEnoughHiddenTests() {
        for (JsonNode problem : PROBLEMS) {
            String id = problem.path("id").asText();
            JsonNode tests = problem.path("tests");

            assertTrue(tests.size() >= MIN_HIDDEN_TESTS, id + ": poucos testes ocultos");
            for (JsonNode test : tests) {
                // o resultado esperado pode ser "0" ou "false", mas nunca vazio
                assertFalse(test.path("args").asText().isBlank(), id + ": teste sem argumentos");
                assertFalse(test.path("expected").asText().isBlank(), id + ": teste sem resultado");
            }
        }
    }
}
