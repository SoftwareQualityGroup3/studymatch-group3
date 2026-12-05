package pt.studymatch.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import pt.studymatch.dto.ApiErrorResponse;
import pt.studymatch.exception.CourseUnitNotFoundException;
import pt.studymatch.exception.DuplicateAcademicRecordException;
import pt.studymatch.exception.DuplicateGroupingContextNameException;
import pt.studymatch.exception.DuplicateStudentNumberException;
import pt.studymatch.exception.DuplicateUsernameException;
import pt.studymatch.exception.GroupingContextNotFoundException;
import pt.studymatch.exception.StudentNotFoundException;
import pt.studymatch.exception.TestConflictException;
import pt.studymatch.exception.TestSessionNotFoundException;
import pt.studymatch.exception.TestUnavailableException;
import pt.studymatch.exception.GroupGenerationNotFoundException;
import pt.studymatch.exception.InvalidGroupConfigurationException;

/**
 * Trata as exceções da aplicação e transforma-as
 * em respostas HTTP consistentes.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    // Erros das validações dos pedidos (400).
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
        MethodArgumentNotValidException exception
    ) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();

        exception.getBindingResult()
            .getFieldErrors()
            .forEach(error ->
                fieldErrors.put(error.getField(), error.getDefaultMessage())
            );

        return ResponseEntity.badRequest()
            .body(new ApiErrorResponse(fieldErrors));
    }

    // Estudante inexistente (404).
    @ExceptionHandler(StudentNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleStudentNotFound(
        StudentNotFoundException exception
    ) {
        return error(HttpStatus.NOT_FOUND, "id", exception.getMessage());
    }

    // Unidade curricular inexistente (404).
    @ExceptionHandler(CourseUnitNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleCourseUnitNotFound(
        CourseUnitNotFoundException exception
    ) {
        return error(HttpStatus.NOT_FOUND, "courseUnitCode", exception.getMessage());
    }

    // Número de estudante repetido (409).
    @ExceptionHandler(DuplicateStudentNumberException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateNumber(
        DuplicateStudentNumberException exception
    ) {
        return error(HttpStatus.CONFLICT, "number", exception.getMessage());
    }

    // Registo académico duplicado (409).
    @ExceptionHandler(DuplicateAcademicRecordException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateAcademicRecord(
        DuplicateAcademicRecordException exception
    ) {
        return error(HttpStatus.CONFLICT, "courseUnitCode", exception.getMessage());
    }

    // Sem credenciais válidas (401).
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiErrorResponse> handleAuthentication(
        AuthenticationException exception
    ) {
        return error(HttpStatus.UNAUTHORIZED, "general", "Authentication is required");
    }

    // Sem permissão (403).
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(
        AccessDeniedException exception
    ) {
        return error(HttpStatus.FORBIDDEN, "general", "Access denied");
    }

    // Parâmetro do URL com o tipo errado, por exemplo /api/students/abc (400).
    // A mensagem é fixa: a do Java ("For input string: ...") não deve chegar ao cliente.
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(
        MethodArgumentTypeMismatchException exception
    ) {
        return error(HttpStatus.BAD_REQUEST, exception.getName(), "Invalid value");
    }

    // Outras regras do domínio (400).
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalArgument(
        IllegalArgumentException exception
    ) {
        return error(HttpStatus.BAD_REQUEST, "general", exception.getMessage());
    }

    // A base de dados recusou o valor (por exemplo, dois pedidos ao mesmo tempo com o mesmo
    // número de estudante: a verificação prévia passa nos dois e só a restrição UNIQUE trava o segundo).
    // Sem isto o ZAP via um 500; agora é um conflito (409), sem detalhes internos na resposta.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrity(
        DataIntegrityViolationException exception
    ) {
        return error(HttpStatus.CONFLICT, "general", "The request conflicts with existing data");
    }

    // Username repetido (409).
    @ExceptionHandler(DuplicateUsernameException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateUsername(
        DuplicateUsernameException exception
    ) {
        return error(HttpStatus.CONFLICT, "username", exception.getMessage());
    }

    // Contexto de agrupamento inexistente (404).
    @ExceptionHandler(GroupingContextNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleGroupingContextNotFound(
        GroupingContextNotFoundException exception
    ) {
        return error(HttpStatus.NOT_FOUND, "id", exception.getMessage());
    }

    // Nome de contexto repetido (409).
    @ExceptionHandler(DuplicateGroupingContextNameException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateGroupingContextName(
        DuplicateGroupingContextNameException exception
    ) {
        return error(HttpStatus.CONFLICT, "name", exception.getMessage());
    }

    // Sessão de teste inexistente (404).
    @ExceptionHandler(TestSessionNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleTestSessionNotFound(
        TestSessionNotFoundException exception
    ) {
        return error(HttpStatus.NOT_FOUND, "competency", exception.getMessage());
    }

    // Item que não é o atual, ou teste já terminado (409).
    @ExceptionHandler(TestConflictException.class)
    public ResponseEntity<ApiErrorResponse> handleTestConflict(
        TestConflictException exception
    ) {
        return error(HttpStatus.CONFLICT, "general", exception.getMessage());
    }

    // Teste indisponível (503).
    @ExceptionHandler(TestUnavailableException.class)
    public ResponseEntity<ApiErrorResponse> handleTestUnavailable(
        TestUnavailableException exception
    ) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, "general", exception.getMessage());
    }

    // Geração inexistente (404).
    @ExceptionHandler(GroupGenerationNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleGroupGenerationNotFound(
        GroupGenerationNotFoundException exception
    ) {
        return error(HttpStatus.NOT_FOUND, "id", exception.getMessage());
    }

    // Não é possível formar grupos de 4 ou 5 (422).
    @ExceptionHandler(InvalidGroupConfigurationException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidGroupConfiguration(
        InvalidGroupConfigurationException exception
    ) {
        return error(HttpStatus.UNPROCESSABLE_CONTENT, "general", exception.getMessage());
    }

    // Monta o corpo de erro comum a toda a API.
    private ResponseEntity<ApiErrorResponse> error(HttpStatus status, String field, String message) {
        return ResponseEntity.status(status)
            .body(new ApiErrorResponse(Map.of(field, message)));
    }
}
