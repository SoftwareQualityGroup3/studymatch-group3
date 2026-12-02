package pt.studymatch.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import pt.studymatch.dto.GroupingContextCreateRequest;
import pt.studymatch.dto.GroupingContextResponse;
import pt.studymatch.dto.GroupingContextStudentsRequest;
import pt.studymatch.service.GroupingContextService;

import java.util.List;

@RestController
@RequestMapping("/api/grouping-contexts")
public class GroupingContextController {

    private final GroupingContextService groupingContextService;

    public GroupingContextController(
        GroupingContextService groupingContextService
    ) {
        this.groupingContextService = groupingContextService;
    }

    // só o docente cria e fica dono do contexto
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

    // o docente vê os seus contextos; os serviços académicos veem todos
    @GetMapping
    @PreAuthorize("hasAnyRole('DOCENTE', 'SERVICOS_ACADEMICOS')")
    public ResponseEntity<List<GroupingContextResponse>> findAll(Authentication authentication) {
        boolean isTeacher = authentication.getAuthorities().stream()
            .anyMatch(authority -> "ROLE_DOCENTE".equals(authority.getAuthority()));

        return ResponseEntity.ok(isTeacher
            ? groupingContextService.findAllOwnedBy(authentication.getName())
            : groupingContextService.findAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('SERVICOS_ACADEMICOS') or "
        + "(hasRole('DOCENTE') and @accessPolicy.isContextOwner(authentication, #id))")
    public ResponseEntity<GroupingContextResponse> findById(
        @PathVariable Long id
    ) {
        return ResponseEntity.ok(
            groupingContextService.findById(id)
        );
    }

    @PutMapping("/{id}/students")
    @PreAuthorize("hasRole('DOCENTE') and @accessPolicy.isContextOwner(authentication, #id)")
    public ResponseEntity<GroupingContextResponse> replaceStudents(
        @PathVariable Long id,
        @Valid @RequestBody GroupingContextStudentsRequest request
    ) {
        return ResponseEntity.ok(
            groupingContextService.replaceStudents(id, request)
        );
    }
}
