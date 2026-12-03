package pt.studymatch.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import pt.studymatch.dto.GenerationResponse;
import pt.studymatch.dto.GenerationSummaryResponse;
import pt.studymatch.dto.MyGroupResponse;
import pt.studymatch.service.GroupGenerationService;

/** Geração e consulta de grupos. */
@RestController
public class GroupGenerationController {

    private final GroupGenerationService service;

    public GroupGenerationController(GroupGenerationService service) {
        this.service = service;
    }

    // só o docente dono do contexto gera
    @PostMapping("/api/grouping-contexts/{id}/generate")
    @PreAuthorize("hasRole('DOCENTE') and "
        + "@generationAccess.isOwnerOrMissingContext(authentication, #id)")
    public ResponseEntity<GenerationResponse> generate(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.generate(id));
    }

    @GetMapping("/api/grouping-contexts/{id}/generations")
    @PreAuthorize("hasRole('SERVICOS_ACADEMICOS') or (hasRole('DOCENTE') and "
        + "@generationAccess.isOwnerOrMissingContext(authentication, #id))")
    public List<GenerationSummaryResponse> findByContext(@PathVariable Long id) {
        return service.findByContext(id);
    }

    @GetMapping("/api/generations/{id}")
    @PreAuthorize("hasRole('SERVICOS_ACADEMICOS') or (hasRole('DOCENTE') and "
        + "@generationAccess.isOwnerOrMissingGeneration(authentication, #id))")
    public GenerationResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    // o estudante vem sempre das credenciais, nunca de um parâmetro
    @GetMapping("/api/me/groups")
    @PreAuthorize("hasRole('ESTUDANTE')")
    public List<MyGroupResponse> myGroups(Authentication authentication) {
        return service.findMyGroups(authentication.getName());
    }
}
