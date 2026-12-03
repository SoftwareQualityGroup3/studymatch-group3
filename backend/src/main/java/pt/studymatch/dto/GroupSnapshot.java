package pt.studymatch.dto;

import java.util.List;

import pt.studymatch.service.matching.GroupExplanation;
import pt.studymatch.service.matching.ScoreTerms;

/** O que é guardado em JSON: não muda se o perfil mudar depois. */
public record GroupSnapshot(
    ScoreTerms scoreTerms,
    List<GroupMemberResponse> members,
    GroupExplanation explanation) {
}
