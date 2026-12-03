package pt.studymatch.dto;

import java.util.List;

public record GroupMemberResponse(Long id, String name, List<CompetencySummary> profileSummary) {
}
