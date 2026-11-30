package pt.studymatch.domain;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

public class StudentProfile {

    /**
     * Resultado de uma competência.
     * score e source são null quando não há qualquer evidência.
     * confidence vai de 0 a 1.
     */
    public record CompetencyResult(
        Double score,
        int evidenceCount,
        ProfileSource source,
        double confidence) {
    }

    private final Map<Competency, CompetencyResult> profiles;

    public StudentProfile(Map<Competency, CompetencyResult> profiles) {
        // Cópia protegida contra alterações diretas.
        this.profiles = Collections.unmodifiableMap(new EnumMap<>(profiles));
    }

    public Map<Competency, CompetencyResult> getProfiles() {
        return profiles;
    }

    public CompetencyResult getProfile(Competency competency) {
        return profiles.get(competency);
    }
}
