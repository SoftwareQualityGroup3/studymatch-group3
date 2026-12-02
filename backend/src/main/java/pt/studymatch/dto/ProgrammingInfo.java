package pt.studymatch.dto;

import java.util.List;

/**
 * O que o estudante vê de um problema de Programação, além do enunciado.
 * Os testes ocultos nunca fazem parte desta resposta.
 */
public record ProgrammingInfo(String signature, List<Example> examples) {

    /** Exemplo visível, escrito para o estudante ler. */
    public record Example(String input, String output) {
    }
}
