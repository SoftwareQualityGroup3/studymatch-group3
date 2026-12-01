package pt.studymatch.questionbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Valida o banco de perguntas de Engenharia de Software (S3-07).
 * Só lê o ficheiro JSON: não precisa de Spring nem de base de dados.
 */
class SoftwareEngineeringQuestionBankTest {

    // Todas as perguntas do ficheiro, lidas uma única vez.
    private static final List<JsonNode> QUESTIONS = new ArrayList<>();
    private static String competency;

    // @BeforeAll: corre uma vez, antes de todos os testes.
    @BeforeAll
    static void loadFile() throws Exception {
        try (InputStream input = SoftwareEngineeringQuestionBankTest.class
            .getResourceAsStream("/question-bank/software-engineering.json")) {

            assertNotNull(input, "software-engineering.json não encontrado");
            JsonNode root = new ObjectMapper().readTree(input);
            competency = root.path("competency").asText();
            root.path("questions").forEach(QUESTIONS::add);
        }
    }

    // ---------- Estrutura do ficheiro ----------

    @Test
    void hasFortyQuestionsOfTheRightCompetency() {
        assertEquals("SOFTWARE_ENGINEERING", competency);
        assertEquals(40, QUESTIONS.size());

        for (JsonNode question : QUESTIONS) {
            assertEquals("SOFTWARE_ENGINEERING", question.path("competency").asText());
        }
    }

    @Test
    void everyLevelHasTwoVariants() {
        // nível -> variantes encontradas
        Map<Integer, Set<Integer>> variants = new HashMap<>();
        for (JsonNode question : QUESTIONS) {
            variants.computeIfAbsent(question.path("level").asInt(), level -> new HashSet<>())
                .add(question.path("variant").asInt());
        }

        assertEquals(20, variants.size());
        for (int level = 1; level <= 20; level++) {
            assertEquals(Set.of(1, 2), variants.get(level), "Nível " + level);
        }
    }

    @Test
    void idsAreUniqueAndMatchLevelAndVariant() {
        Set<String> ids = new HashSet<>();
        for (JsonNode question : QUESTIONS) {
            String expected = String.format("software-engineering-l%02d-v%02d",
                question.path("level").asInt(), question.path("variant").asInt());

            assertEquals(expected, question.path("id").asText());
            assertTrue(ids.add(expected), "ID repetido: " + expected);
        }
    }

    @Test
    void everyQuestionHasStatementTypeAndExplanation() {
        for (JsonNode question : QUESTIONS) {
            String id = question.path("id").asText();
            String statement = question.path("statement").asText();

            assertFalse(statement.isBlank(), "Enunciado vazio em " + id);
            // 4000 é o tamanho da coluna statement na base de dados.
            assertTrue(statement.length() <= 4000, "Enunciado longo em " + id);
            // A issue pede cenário ou código no enunciado.
            assertTrue(question.path("type").asText().matches("SCENARIO|CODE"), "Tipo em " + id);
            assertFalse(question.path("explanation").asText().isBlank(), "Explicação em " + id);
        }
    }

    @Test
    void everyQuestionHasFourDistinctOptionsAndAValidAnswer() {
        for (JsonNode question : QUESTIONS) {
            String id = question.path("id").asText();
            Set<String> optionIds = new HashSet<>();
            Set<String> optionTexts = new HashSet<>();

            for (JsonNode option : question.path("options")) {
                optionIds.add(option.path("id").asText());
                String text = option.path("text").asText();
                assertFalse(text.isBlank(), "Opção vazia em " + id);
                assertTrue(optionTexts.add(text), "Opções repetidas em " + id);
            }

            assertEquals(4, question.path("options").size(), "Número de opções em " + id);
            assertEquals(Set.of("A", "B", "C", "D"), optionIds, "Letras em " + id);
            assertTrue(optionIds.contains(question.path("correctOption").asText()),
                "Resposta certa inválida em " + id);
        }
    }

    @Test
    void statementsAreNotRepeated() {
        Set<String> statements = new HashSet<>();
        for (JsonNode question : QUESTIONS) {
            assertTrue(statements.add(question.path("statement").asText()),
                "Enunciado repetido em " + question.path("id").asText());
        }
    }

    @Test
    void correctAnswersAreSpreadAcrossTheLetters() {
        // Evita que escolher sempre a mesma letra dê boa nota.
        Map<String, Integer> count = new HashMap<>();
        for (JsonNode question : QUESTIONS) {
            count.merge(question.path("correctOption").asText(), 1, Integer::sum);
        }

        for (String letter : List.of("A", "B", "C", "D")) {
            int times = count.getOrDefault(letter, 0);
            assertTrue(times >= 8 && times <= 12, "Letra " + letter + ": " + times);
        }
    }

    // ---------- Respostas confirmadas a correr código ----------

    // Texto da opção marcada como certa numa pergunta.
    private static String correctText(String idSuffix) {
        JsonNode question = QUESTIONS.stream()
            .filter(q -> q.path("id").asText().endsWith(idSuffix))
            .findFirst()
            .orElseThrow();

        for (JsonNode option : question.path("options")) {
            if (option.path("id").asText().equals(question.path("correctOption").asText())) {
                return option.path("text").asText();
            }
        }
        throw new AssertionError("Sem opção certa em " + idSuffix);
    }

    // Classes da pergunta l09-v01.
    private static class Retangulo {
        int largura;
        int altura;

        void setLargura(int valor) {
            largura = valor;
        }

        void setAltura(int valor) {
            altura = valor;
        }
    }

    private static class Quadrado extends Retangulo {
        @Override
        void setLargura(int valor) {
            largura = valor;
            altura = valor;
        }

        @Override
        void setAltura(int valor) {
            setLargura(valor);
        }
    }

    @Test
    void level9SquareBreaksTheExpectedArea() {
        Retangulo r = new Quadrado();
        r.setLargura(5);
        r.setAltura(4);

        assertEquals(16, r.largura * r.altura);
        assertEquals("Substituição de Liskov", correctText("l09-v01"));
    }

    // Classe da pergunta l11-v01.
    private static class Config {
        private static Config instancia;

        private Config() {
        }

        static Config obter() {
            if (instancia == null) {
                instancia = new Config();
            }
            return instancia;
        }
    }

    @Test
    void level11SingletonReturnsTheSameInstance() {
        assertSame(Config.obter(), Config.obter());
        assertEquals("Singleton", correctText("l11-v01"));
    }

    @Test
    void level20ShortCircuitSkipsTheSecondCondition() {
        // Guarda cada valor com que "b > 0" foi realmente avaliada.
        List<Boolean> evaluations = new ArrayList<>();

        for (int a : new int[] {1, -1}) {
            int b = 1;
            boolean result = a > 0 && record(evaluations, b > 0);
            assertEquals(a > 0, result);
        }

        // Só foi avaliada uma vez, e deu verdadeiro.
        assertEquals(List.of(true), evaluations);
        assertTrue(correctText("l20-v01").contains("b > 0 nunca é falsa"));
    }

    private static boolean record(List<Boolean> evaluations, boolean value) {
        evaluations.add(value);
        return value;
    }

    @Test
    void level20ThreeIndependentIfsHaveEightPaths() {
        Set<String> paths = new HashSet<>();

        // Experimenta todas as combinações de a, b e c.
        for (boolean a : new boolean[] {true, false}) {
            for (boolean b : new boolean[] {true, false}) {
                for (boolean c : new boolean[] {true, false}) {
                    paths.add((a ? "p" : "-") + (b ? "q" : "-") + (c ? "r" : "-"));
                }
            }
        }

        int complexity = 3 + 1; // três decisões + 1
        assertEquals(complexity + " e " + paths.size(), correctText("l20-v02"));
    }
}
