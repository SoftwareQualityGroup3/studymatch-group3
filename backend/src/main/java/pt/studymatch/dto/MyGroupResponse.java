package pt.studymatch.dto;

import java.time.Instant;
import java.util.List;

import pt.studymatch.domain.Competency;

/** Visão do estudante: sem scores nem níveis dos colegas. */
public record MyGroupResponse(
    Long contextId,
    String contextName,
    Long generationId,
    Instant generatedAt,
    int groupNumber,
    List<String> memberNames,
    List<Competency> coveredCompetencies) {
}
