package pt.studymatch.dto;

import java.util.List;

import pt.studymatch.service.matching.GroupExplanation;
import pt.studymatch.service.matching.ScoreTerms;

public record GroupResponse(
    int number,
    int score,
    ScoreTerms scoreTerms,
    List<GroupMemberResponse> members,
    GroupExplanation explanation) {
}
