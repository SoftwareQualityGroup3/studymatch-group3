package pt.studymatch.security;

import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import pt.studymatch.domain.AppUser;
import pt.studymatch.repository.AppUserRepository;
import pt.studymatch.repository.GroupingContextRepository;

/**
 * Regras de propriedade: "isto pertence a quem está a pedir?".
 *
 * O papel (ESTUDANTE, DOCENTE...) é verificado no @PreAuthorize.
 * Aqui só se verifica de quem é o recurso.
 */
// O nome "accessPolicy" é o que se usa no @PreAuthorize: @accessPolicy.metodo(...)
@Component("accessPolicy")
public class AccessPolicy {

    private final AppUserRepository appUserRepository;
    private final GroupingContextRepository groupingContextRepository;

    public AccessPolicy(AppUserRepository appUserRepository,
                        GroupingContextRepository groupingContextRepository) {
        this.appUserRepository = appUserRepository;
        this.groupingContextRepository = groupingContextRepository;
    }

    /** O utilizador autenticado está ligado a este estudante? */
    public boolean isOwnStudent(Authentication authentication, Long studentId) {
        return findUser(authentication)
            .map(user -> user.getStudent() != null
                && user.getStudent().getId().equals(studentId))
            .orElse(false);
    }

    /** O estudante está em algum contexto criado por este docente? */
    public boolean isStudentInMyContexts(Authentication authentication, Long studentId) {
        return findUser(authentication)
            .map(user -> groupingContextRepository
                .existsByOwnerUserIdAndEligibleStudentsId(user.getId(), studentId))
            .orElse(false);
    }

    /** Este contexto foi criado por este utilizador? */
    public boolean isContextOwner(Authentication authentication, Long contextId) {
        return findUser(authentication)
            .map(user -> groupingContextRepository.findById(contextId)
                .map(context -> context.isOwnedBy(user.getId()))
                .orElse(false)) // contexto inexistente
            .orElse(false);     // utilizador desconhecido
    }

    // Procura o utilizador autenticado na base de dados, pelo username.
    private Optional<AppUser> findUser(Authentication authentication) {
        if (authentication == null) {
            return Optional.empty();
        }
        return appUserRepository.findByUsername(authentication.getName());
    }
}
