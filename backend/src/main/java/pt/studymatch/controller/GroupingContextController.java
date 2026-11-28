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
import org.springframework.web.bind.annotation.RestController;
import pt.studymatch.dto.GroupingContextCreateRequest;
import pt.studymatch.dto.GroupingContextResponse;
import pt.studymatch.dto.GroupingContextStudentsRequest;
import pt.studymatch.service.GroupingContextService;

/**
 * Contextos de agrupamento.
 * O @PreAuthorize é avaliado antes do método: se for falso, responde 403.
 */
@RestController
@RequestMapping("/api/grouping-contexts")
public class GroupingContextController {

    private final GroupingContextService groupingContextService;

    public GroupingContextController(GroupingContextService groupingContextService) {
        this.groupingContextService = groupingContextService;
    }

    // Só o docente cria; o seu username segue para o serviço para ficar dono.
    @PostMapping
    @PreAuthorize("hasRole('DOCENTE')")
    public ResponseEntity<GroupingContextResponse> create(
        @Valid @RequestBody GroupingContextCreateRequest request,
        Authentication authentication
    ) {
        GroupingContextResponse response =
            groupingContextService.create(request, authentication.getName());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // O docente vê os seus contextos; os Serviços Académicos veem todos.
    @GetMapping
    @PreAuthorize("hasAnyRole('DOCENTE', 'SERVICOS_ACADEMICOS')")
    public ResponseEntity<List<GroupingContextResponse>> findAll(Authentication authentication) {
        boolean isTeacher = authentication.getAuthorities().stream()
            .anyMatch(authority -> "ROLE_DOCENTE".equals(authority.getAuthority()));

        return ResponseEntity.ok(isTeacher
            ? groupingContextService.findAllOwnedBy(authentication.getName())
            : groupingContextService.findAll());
    }

    // #id é o parâmetro do método; authentication é o utilizador autenticado.
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('SERVICOS_ACADEMICOS') or "
        + "(hasRole('DOCENTE') and @accessPolicy.isContextOwner(authentication, #id))")
    public ResponseEntity<GroupingContextResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(groupingContextService.findById(id));
    }

    // Alterar os estudantes é só para o dono.
    @PutMapping("/{id}/students")
    @PreAuthorize("hasRole('DOCENTE') and @accessPolicy.isContextOwner(authentication, #id)")
    public ResponseEntity<GroupingContextResponse> replaceStudents(
        @PathVariable Long id,
        @Valid @RequestBody GroupingContextStudentsRequest request
    ) {
        return ResponseEntity.ok(groupingContextService.replaceStudents(id, request));
    }
}
