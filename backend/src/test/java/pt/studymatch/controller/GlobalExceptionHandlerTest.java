package pt.studymatch.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import pt.studymatch.dto.ApiErrorResponse;

/**
 * Testa o tratador de erros sem Spring: chama o método diretamente.
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void aDatabaseConstraintViolationIsAConflictAndNotAServerError() {
        // o texto interno (nome da restrição, SQL) nunca deve chegar ao cliente
        var exception = new DataIntegrityViolationException("Duplicate entry 'X' for key 'uk_student_number'");

        ResponseEntity<ApiErrorResponse> response = handler.handleDataIntegrity(exception);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        String body = response.getBody().toString();
        assertFalse(body.contains("uk_student_number"));
        assertFalse(body.contains("Duplicate entry"));
    }
}
