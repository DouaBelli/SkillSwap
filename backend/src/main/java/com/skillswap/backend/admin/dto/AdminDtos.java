package com.skillswap.backend.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

/** Request and response bodies of the administrator API. */
public final class AdminDtos {

    private AdminDtos() {
    }

    /** POST /api/admin/reports/{id}/resolve (the note is required, FR-20) */
    public record ResolveBody(
            @NotBlank(message = "Choose a decision.")
            @Pattern(regexp = "DISMISSED|OFFER_HIDDEN|USER_BLOCKED",
                    message = "The decision must be DISMISSED, OFFER_HIDDEN or USER_BLOCKED.") String action,
            @NotBlank(message = "Please write a short note for your decision.")
            @Size(max = 500, message = "The note can be at most 500 characters.") String note) {
    }

    /** POST /api/admin/blocks/{id}/unblock (the reason is required) */
    public record UnblockBody(
            @NotBlank(message = "Please give a reason for unblocking.")
            @Size(max = 500, message = "The reason can be at most 500 characters.") String reason) {
    }

    /**
     * One report as the administrator sees it.
     *
     * targetType = OFFER, REQUEST or USER (what was reported)
     * reportedBlocked = true when the reported user already has an active block
     */
    public record ReportView(
            Integer reportId,
            String reasonCode,
            String note,
            String status,
            OffsetDateTime createdAt,
            Integer reporterId,
            String reporterName,
            Integer reportedUserId,
            String reportedUserName,
            boolean reportedBlocked,
            String targetType,
            Integer offerId,
            String offerTitle,
            String offerStatus,
            Integer requestId,
            String requestOfferTitle,
            String resolutionAction,
            String adminNote,
            OffsetDateTime reviewedAt,
            String reviewedByName) {
    }

    /** One active block, shown in the "Blocked users" list. */
    public record BlockView(
            Integer blockId,
            Integer userId,
            String userName,
            String reason,
            Integer reportId,
            OffsetDateTime blockedAt,
            String blockedByName) {
    }

    /** Returned after resolving a report, so the screen can show a success message (NFR-2). */
    public record ResolveResult(String message, ReportView report) {
    }

    /** Returned after unblocking. */
    public record UnblockResult(String message) {
    }
}
