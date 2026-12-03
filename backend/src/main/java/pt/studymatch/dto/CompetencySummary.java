package pt.studymatch.dto;

import pt.studymatch.domain.Competency;
import pt.studymatch.domain.ProfileSource;

public record CompetencySummary(
    Competency competency,
    double level,
    ProfileSource source,
    double confidence) {
}
