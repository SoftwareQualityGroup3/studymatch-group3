package pt.studymatch.dto;

/**
 * O que um Docente vê na lista de estudantes: sem email.
 * O id vai porque é preciso para abrir o estudante.
 */
public record StudentSummaryResponse(
    Long id,
    String number,
    String name,
    String course,
    int curricularYear
) {

    // Cria o resumo a partir da resposta completa, deixando o email de fora.
    public static StudentSummaryResponse from(StudentResponse student) {
        return new StudentSummaryResponse(
            student.id(),
            student.number(),
            student.name(),
            student.course(),
            student.curricularYear()
        );
    }
}
