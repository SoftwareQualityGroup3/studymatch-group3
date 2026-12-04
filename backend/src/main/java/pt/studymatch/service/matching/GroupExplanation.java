package pt.studymatch.service.matching;

import java.util.List;

import pt.studymatch.domain.Competency;

/** Explicação de um grupo. É calculada pelo GroupExplainer (S3-17). */
public record GroupExplanation(
    List<Help> helpMap,
    List<Resilience> resilience,
    List<String> reasons,
    List<Long> welcomedStudents) {

    public record Help(String helperName, String helpedName, Competency competency, double points) {
    }

    public record Resilience(Competency competency, Status status, int strongMembers) {
    }

    public enum Status {
        GREEN, YELLOW, RED
    }
}
