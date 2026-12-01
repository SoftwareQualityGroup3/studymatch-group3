package pt.studymatch.controller;

import java.util.List;

import jakarta.validation.Valid;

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
 *
 * O controller recebe os pedidos HTTP e delega a lógica
 * para os serviços correspondentes.
 */
@RestController
@RequestMapping("/api/students")
public class StudentController {

    // quem pode ver os dados de um estudante concreto (#id é o id do URL)
    private static final String CAN_VIEW_STUDENT =
        "hasRole('SERVICOS_ACADEMICOS')"
            + " or (hasRole('ESTUDANTE') and @accessPolicy.isOwnStudent(authentication, #id))"
            + " or (hasRole('DOCENTE') and @accessPolicy.isStudentInMyContexts(authentication, #id))";

    private final StudentService studentService;
    private final ProfileService profileService;

    /**
     * O Spring injeta automaticamente os serviços necessários.
     */
    public StudentController(StudentService studentService, ProfileService profileService) {
        this.studentService = studentService;
        this.profileService = profileService;
    }

    /**
     * Cria um novo estudante.
     *
     * POST /api/students
     */
    @PostMapping
    @PreAuthorize("hasRole('SERVICOS_ACADEMICOS')")
    public ResponseEntity<StudentResponse> create(
        @Valid @RequestBody StudentRequest request) {

        StudentResponse student = studentService.create(request);

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(student);
    }

    /**
     * Devolve todos os estudantes ou filtra por query (q) e curso (course).
     *
     * GET /api/students?q=...&course=...
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('SERVICOS_ACADEMICOS', 'DOCENTE')")
    public ResponseEntity<List<?>> findAll(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String course,
        Authentication authentication) {

        boolean isTeacher = authentication.getAuthorities().stream()
            .anyMatch(authority -> "ROLE_DOCENTE".equals(authority.getAuthority()));

        // o docente não vê nem pesquisa o email
        if (isTeacher) {
            return ResponseEntity.ok(studentService.searchWithoutEmail(q, course)
                .stream()
                .map(StudentSummaryResponse::from)
                .toList());
        }

        List<StudentResponse> students = studentService.search(q, course);

        return ResponseEntity.ok(students);
    }

    /**
     * Devolve um estudante através do id.
     *
     * GET /api/students/{id}
     */
    @GetMapping("/{id}")
    @PreAuthorize(CAN_VIEW_STUDENT)
    public ResponseEntity<StudentResponse> findById(
        @PathVariable Long id) {

        StudentResponse student = studentService.findById(id);

        return ResponseEntity.ok(student);
    }

    /**
     * Atualiza um estudante existente.
     *
     * PUT /api/students/{id}
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SERVICOS_ACADEMICOS')")
    public ResponseEntity<StudentResponse> update(
        @PathVariable Long id,
        @Valid @RequestBody StudentRequest request) {

        StudentResponse student = studentService.update(id, request);

        return ResponseEntity.ok(student);
    }

    /**
     * Devolve o perfil académico de um estudante através do id.
     *
     * GET /api/students/{id}/profile
     */
    @GetMapping("/{id}/profile")
    @PreAuthorize(CAN_VIEW_STUDENT)
    public ResponseEntity<StudentProfile> getProfile(@PathVariable Long id) {
        StudentProfile profile = profileService.getProfileForStudent(id);
        return ResponseEntity.ok(profile);
    }
}
