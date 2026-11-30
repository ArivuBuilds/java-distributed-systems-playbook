package com.arivubuilds.ai.events.model;

import jakarta.validation.constraints.NotBlank;

public record DocumentIngestEvent(
        @NotBlank(message = "eventId is required for idempotent deduplication")
        String eventId,
        @NotBlank(message = "tenantId is required")
        String tenantId,
        @NotBlank(message = "documentId is required")
        String documentId,
        @NotBlank(message = "rawContent is required")
        String rawContent,
        boolean simulatePermanentFailure
) {
}
