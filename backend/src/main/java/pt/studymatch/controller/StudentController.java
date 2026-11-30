package pt.studymatch.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pt.studymatch.domain.StudentProfile;
import pt.studymatch.dto.StudentRequest;
import pt.studymatch.dto.StudentResponse;
import pt.studymatch.dto.StudentSummaryResponse;
import pt.studymatch.service.ProfileService;
import pt.studymatch.service.StudentService;

/**
 * Controller responsável pelos endpoints da API de estudantes.
 * O @PreAuthorize decide quem pode chamar cada método (403 se não puder).
 */
@RestController
@RequestMapping("/api/students")
public class StudentController {

    // Quem pode ver os dados de um estudante concreto (#id é o id do URL).
    private static final String CAN_VIEW_STUDENT =
        "hasRole('SERVICOS_ACADEMICOS')"
            + " or (hasRole('ESTUDANTE') and @accessPolicy.isOwnStudent(authentication, #id))"
            + " or (hasRole('DOCENTE') and @accessPolicy.isStudentInMyContexts(authentication, #id))";

    private final StudentService studentService;
    private final ProfileService profileService;

    public StudentController(StudentService studentService, ProfileService profileService) {
        this.studentService = studentService;
        this.profileService = profileService;
    }

    /** Cria um novo estudante. */
    @PostMapping
    @PreAuthorize("hasRole('SERVICOS_ACADEMICOS')")
    public ResponseEntity<StudentResponse> create(@Valid @RequestBody StudentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studentService.create(request));
    }

    /** Lista ou pesquisa estudantes; o Docente não vê nem pesquisa o email. */
    @GetMapping
    @PreAuthorize("hasAnyRole('SERVICOS_ACADEMICOS', 'DOCENTE')")
    public ResponseEntity<List<?>> findAll(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String course,
        Authentication authentication) {

        boolean isTeacher = authentication.getAuthorities().stream()
            .anyMatch(authority -> "ROLE_DOCENTE".equals(authority.getAuthority()));

        if (isTeacher) {
            return ResponseEntity.ok(studentService.searchWithoutEmail(q, course)
                .stream()
                .map(StudentSummaryResponse::from)
                .toList());
        }
        return ResponseEntity.ok(studentService.search(q, course));
    }

    /** Devolve um estudante pelo id. */
    @GetMapping("/{id}")
    @PreAuthorize(CAN_VIEW_STUDENT)
    public ResponseEntity<StudentResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.findById(id));
    }

    /** Atualiza um estudante existente. */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SERVICOS_ACADEMICOS')")
    public ResponseEntity<StudentResponse> update(
        @PathVariable Long id,
        @Valid @RequestBody StudentRequest request) {

        return ResponseEntity.ok(studentService.update(id, request));
    }

    /** Perfil de competências de um estudante. */
    @GetMapping("/{id}/profile")
    @PreAuthorize(CAN_VIEW_STUDENT)
    public ResponseEntity<StudentProfile> getProfile(@PathVariable Long id) {
        return ResponseEntity.ok(profileService.getProfileForStudent(id));
    }
}
