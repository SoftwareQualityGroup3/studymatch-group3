package pt.studymatch.security;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import pt.studymatch.domain.GroupingContext;
import pt.studymatch.repository.AppUserRepository;
import pt.studymatch.repository.GroupGenerationRepository;
import pt.studymatch.repository.GroupingContextRepository;

/**
 * Propriedade nos endpoints de grupos. Um recurso inexistente é deixado
 * passar para o serviço responder 404; um recurso de outro docente dá 403.
 */
@Component("generationAccess")
public class GenerationAccessPolicy {

    private final AppUserRepository appUserRepository;
    private final GroupingContextRepository contextRepository;
    private final GroupGenerationRepository generationRepository;

    public GenerationAccessPolicy(AppUserRepository appUserRepository,
                                  GroupingContextRepository contextRepository,
                                  GroupGenerationRepository generationRepository) {
        this.appUserRepository = appUserRepository;
        this.contextRepository = contextRepository;
        this.generationRepository = generationRepository;
    }

    @Transactional(readOnly = true)
    public boolean isOwnerOrMissingContext(Authentication authentication, Long contextId) {
        return contextRepository.findById(contextId)
            .map(context -> isOwner(authentication, context))
            .orElse(true);
    }

    @Transactional(readOnly = true)
    public boolean isOwnerOrMissingGeneration(Authentication authentication, Long generationId) {
        return generationRepository.findById(generationId)
            .map(generation -> isOwner(authentication, generation.getContext()))
            .orElse(true);
    }

    private boolean isOwner(Authentication authentication, GroupingContext context) {
        return appUserRepository.findByUsername(authentication.getName())
            .map(user -> context.isOwnedBy(user.getId()))
            .orElse(false);
    }
}
