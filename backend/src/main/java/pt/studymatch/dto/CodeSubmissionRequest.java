package pt.studymatch.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Código enviado para o problema atual.
 * position identifica o problema a que se está a responder.
 */
public record CodeSubmissionRequest(
    @NotNull Integer position,
    @NotBlank @Size(max = 20_000) String code
) {
}
