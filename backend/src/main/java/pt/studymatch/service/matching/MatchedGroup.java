package pt.studymatch.service.matching;

import java.util.List;

/** Um grupo proposto pelo matcher. */
public record MatchedGroup(
    List<Long> studentIds,
    int score,
    ScoreTerms scoreTerms,
    GroupExplanation explanation) {
}
