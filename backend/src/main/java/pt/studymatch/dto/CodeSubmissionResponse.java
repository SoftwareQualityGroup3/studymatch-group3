package pt.studymatch.dto;

/**
 * Resultado de uma submissão: só contagens e a mensagem de compilação,
 * nunca o conteúdo dos testes ocultos.
 *
 * @param expired verdadeiro se o código chegou fora do tempo (não foi avaliado)
 * @param session estado do teste depois da submissão, já com o problema seguinte
 */
public record CodeSubmissionResponse(
    int passedTests,
    int totalTests,
    String compilationError,
    boolean expired,
    TestSessionResponse session
) {
}
