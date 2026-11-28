package pt.studymatch.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import pt.studymatch.dto.ApiErrorResponse;
import pt.studymatch.exception.CourseUnitNotFoundException;
import pt.studymatch.exception.DuplicateAcademicRecordException;
import pt.studymatch.exception.DuplicateGroupingContextNameException;
import pt.studymatch.exception.DuplicateStudentNumberException;
import pt.studymatch.exception.DuplicateUsernameException;
import pt.studymatch.exception.GroupingContextNotFoundException;
import pt.studymatch.exception.StudentNotFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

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

    @ExceptionHandler(StudentNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleStudentNotFound(
        StudentNotFoundException exception
    ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(new ApiErrorResponse(
                Map.of("id", exception.getMessage())
            ));
    }

    @ExceptionHandler(CourseUnitNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleCourseUnitNotFound(
        CourseUnitNotFoundException exception
    ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(new ApiErrorResponse(
                Map.of("courseUnitCode", exception.getMessage())
            ));
    }

    @ExceptionHandler(DuplicateStudentNumberException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateNumber(
        DuplicateStudentNumberException exception
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(new ApiErrorResponse(
                Map.of("number", exception.getMessage())
            ));
    }

    @ExceptionHandler(DuplicateAcademicRecordException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateAcademicRecord(
        DuplicateAcademicRecordException exception
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(new ApiErrorResponse(
                Map.of("courseUnitCode", exception.getMessage())
            ));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiErrorResponse> handleAuthentication(
        AuthenticationException exception
    ) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body(new ApiErrorResponse(
                Map.of("general", "Authentication is required")
            ));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(
        AccessDeniedException exception
    ) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body(new ApiErrorResponse(
                Map.of("general", "Access denied")
            ));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalArgument(
        IllegalArgumentException exception
    ) {
        return ResponseEntity.badRequest()
            .body(new ApiErrorResponse(
                Map.of("general", exception.getMessage())
            ));
    }

    @ExceptionHandler(DuplicateUsernameException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateUsername(
        DuplicateUsernameException exception
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(new ApiErrorResponse(
                Map.of("username", exception.getMessage())
            ));
    }

    @ExceptionHandler(GroupingContextNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleGroupingContextNotFound(
        GroupingContextNotFoundException exception
    ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(new ApiErrorResponse(
                Map.of("id", exception.getMessage())
            ));
    }

    @ExceptionHandler(DuplicateGroupingContextNameException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateGroupingContextName(
        DuplicateGroupingContextNameException exception
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(new ApiErrorResponse(
                Map.of("name", exception.getMessage())
            ));
    }
}
