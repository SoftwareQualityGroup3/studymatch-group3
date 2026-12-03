package pt.studymatch.service.matching;

import pt.studymatch.domain.ProfileSource;

/** Nível (0 a 20), origem e confiança (0 a 1) numa competência. */
public record CompetencyLevel(double level, ProfileSource source, double confidence) {
}
