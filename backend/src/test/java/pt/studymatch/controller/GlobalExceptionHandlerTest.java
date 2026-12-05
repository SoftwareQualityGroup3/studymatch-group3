package pt.studymatch.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import pt.studymatch.dto.ApiErrorResponse;
import pt.studymatch.exception.CourseUnitNotFoundException;
import pt.studymatch.exception.DuplicateAcademicRecordException;
import pt.studymatch.exception.DuplicateGroupingContextNameException;
import pt.studymatch.exception.DuplicateStudentNumberException;
import pt.studymatch.exception.DuplicateUsernameException;
import pt.studymatch.exception.GroupGenerationNotFoundException;
import pt.studymatch.exception.GroupingContextNotFoundException;
import pt.studymatch.exception.InvalidGroupConfigurationException;
import pt.studymatch.exception.StudentNotFoundException;
import pt.studymatch.exception.TestConflictException;
import pt.studymatch.exception.TestSessionNotFoundException;
import pt.studymatch.exception.TestUnavailableException;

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

    // verifica o estado, o campo e a mensagem, e que o corpo não tem nada interno do Java
    private static void assertError(ResponseEntity<ApiErrorResponse> response,
                                    HttpStatus status, String field, String message) {
        assertEquals(status, response.getStatusCode());
        assertEquals(message, response.getBody().fieldErrors().get(field));
        assertEquals(1, response.getBody().fieldErrors().size());
        String body = response.getBody().toString();
        assertFalse(body.contains("Exception"));
        assertFalse(body.contains("pt.studymatch"));
        assertFalse(body.contains("\tat "));
    }

    @Test
    void studentNotFoundIs404() {
        assertError(handler.handleStudentNotFound(new StudentNotFoundException(7L)),
            HttpStatus.NOT_FOUND, "id", "Student with id 7 was not found");
    }

    @Test
    void courseUnitNotFoundIs404() {
        assertError(handler.handleCourseUnitNotFound(new CourseUnitNotFoundException("PROG1")),
            HttpStatus.NOT_FOUND, "courseUnitCode", "Course unit with code PROG1 was not found");
    }

    @Test
    void duplicateStudentNumberIs409() {
        assertError(handler.handleDuplicateNumber(new DuplicateStudentNumberException("51732")),
            HttpStatus.CONFLICT, "number", "Student number 51732 already exists");
    }

    @Test
    void duplicateAcademicRecordIs409() {
        assertError(handler.handleDuplicateAcademicRecord(
                new DuplicateAcademicRecordException(1L, "PROG1")),
            HttpStatus.CONFLICT, "courseUnitCode",
            "Student 1 already has a record for course unit PROG1");
    }

    @Test
    void missingCredentialsIs401WithAFixedMessage() {
        // a mensagem da exceção original não chega ao cliente
        assertError(handler.handleAuthentication(new BadCredentialsException("hash=abc123")),
            HttpStatus.UNAUTHORIZED, "general", "Authentication is required");
    }

    @Test
    void wrongRoleIs403WithAFixedMessage() {
        assertError(handler.handleAccessDenied(new AccessDeniedException("ROLE_X em /interno")),
            HttpStatus.FORBIDDEN, "general", "Access denied");
    }

    @Test
    void aDomainRuleViolationIs400() {
        assertError(handler.handleIllegalArgument(
                new IllegalArgumentException("curricularYear must be between 1 and 5")),
            HttpStatus.BAD_REQUEST, "general", "curricularYear must be between 1 and 5");
    }

    @Test
    void aWrongTypeInTheUrlUsesAFixedMessage() throws Exception {
        MethodParameter parameter = new MethodParameter(
            GlobalExceptionHandlerTest.class.getDeclaredMethod("sampleEndpoint", Long.class), 0);
        var exception = new MethodArgumentTypeMismatchException(
            "abc", Long.class, "id", parameter, new NumberFormatException("For input string"));

        assertError(handler.handleTypeMismatch(exception),
            HttpStatus.BAD_REQUEST, "id", "Invalid value");
    }

    @Test
    void aDatabaseConflictUsesAFixedMessage() {
        assertError(handler.handleDataIntegrity(
                new DataIntegrityViolationException("Duplicate entry 'X' for key 'uk'")),
            HttpStatus.CONFLICT, "general", "The request conflicts with existing data");
    }

    @Test
    void duplicateUsernameIs409() {
        assertError(handler.handleDuplicateUsername(new DuplicateUsernameException("ana")),
            HttpStatus.CONFLICT, "username", "Username ana already exists");
    }

    @Test
    void groupingContextNotFoundIs404() {
        assertError(handler.handleGroupingContextNotFound(new GroupingContextNotFoundException(3L)),
            HttpStatus.NOT_FOUND, "id", "Grouping context with id 3 was not found");
    }

    @Test
    void duplicateGroupingContextNameIs409() {
        assertError(handler.handleDuplicateGroupingContextName(
                new DuplicateGroupingContextNameException("Turma A")),
            HttpStatus.CONFLICT, "name", "Grouping context name 'Turma A' already exists");
    }

    @Test
    void testSessionNotFoundIs404() {
        assertError(handler.handleTestSessionNotFound(new TestSessionNotFoundException()),
            HttpStatus.NOT_FOUND, "competency", "Test session not found");
    }

    @Test
    void testConflictIs409() {
        assertError(handler.handleTestConflict(new TestConflictException("Test already finished")),
            HttpStatus.CONFLICT, "general", "Test already finished");
    }

    @Test
    void testUnavailableIs503() {
        assertError(handler.handleTestUnavailable(new TestUnavailableException("Code runner unavailable")),
            HttpStatus.SERVICE_UNAVAILABLE, "general", "Code runner unavailable");
    }

    @Test
    void groupGenerationNotFoundIs404() {
        assertError(handler.handleGroupGenerationNotFound(new GroupGenerationNotFoundException(9L)),
            HttpStatus.NOT_FOUND, "id", "Group generation with id 9 was not found");
    }

    @Test
    void impossibleGroupConfigurationIs422() {
        assertError(handler.handleInvalidGroupConfiguration(new InvalidGroupConfigurationException(7)),
            HttpStatus.UNPROCESSABLE_CONTENT, "general", "Cannot split 7 students into groups of 4 or 5");
    }

    // só serve para o teste acima ter um parâmetro real (MethodParameter)
    @SuppressWarnings("unused")
    private void sampleEndpoint(Long id) {
    }
}
