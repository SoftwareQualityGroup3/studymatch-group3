package pt.studymatch.dto;

import java.time.Instant;
import java.util.List;

public record GenerationResponse(
    Long id,
    Long contextId,
    Instant generatedAt,
    String strategy,
    List<GroupResponse> groups) {
}
