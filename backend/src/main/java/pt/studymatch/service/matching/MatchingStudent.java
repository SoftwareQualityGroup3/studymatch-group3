package pt.studymatch.service.matching;

import java.util.Map;

import pt.studymatch.domain.Competency;

/** Estudante visto pelo matcher. Competências sem dados não entram no mapa. */
public record MatchingStudent(Long id, String name, Map<Competency, CompetencyLevel> levels) {
}
