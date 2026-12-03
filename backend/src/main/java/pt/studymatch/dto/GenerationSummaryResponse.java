package pt.studymatch.dto;

import java.time.Instant;

public record GenerationSummaryResponse(Long id, Instant generatedAt, String strategy) {
}
