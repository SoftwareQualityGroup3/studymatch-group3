package pt.studymatch.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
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

    @Test
    void aWrongTypeInTheUrlIsABadRequestWithoutTheJavaMessage() throws Exception {
        // por exemplo GET /api/students/abc: o id devia ser um número
        MethodParameter parameter = new MethodParameter(
            GlobalExceptionHandlerTest.class.getDeclaredMethod("sampleEndpoint", Long.class), 0);
        var exception = new MethodArgumentTypeMismatchException(
            "abc", Long.class, "id", parameter, new NumberFormatException("For input string: \"abc\""));

        ResponseEntity<ApiErrorResponse> response = handler.handleTypeMismatch(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        String body = response.getBody().toString();
        assertTrue(body.contains("id"));
        assertFalse(body.contains("For input string"));
        assertFalse(body.contains("NumberFormat"));
    }

    // só serve para o teste acima ter um parâmetro real (MethodParameter)
    @SuppressWarnings("unused")
    private void sampleEndpoint(Long id) {
    }
}
