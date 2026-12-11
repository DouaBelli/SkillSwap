package com.skillswap.backend.report.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Request and response bodies of the report API. */
public final class ReportDtos {

    private ReportDtos() {
    }

    /**
     * POST /api/reports (FR-19)
     *
     * type       = OFFER, USER or REQUEST (what is reported)
     * targetId   = the offer id, the user id or the request id
     * reasonCode = BAD_ADVICE, RUDE_BEHAVIOUR, FAKE_POINTS, SPAM, OTHER, or NO_CONFIRMATION
     *              (NO_CONFIRMATION: only the volunteer, only on a request, 7 days after "Service performed")
     * note       = optional, up to 500 characters
     */
    public record CreateReportBody(
            @NotBlank(message = "Choose what you want to report.")
            @Pattern(regexp = "OFFER|USER|REQUEST", message = "The type must be OFFER, USER or REQUEST.") String type,
            @NotNull(message = "Choose what you want to report.") Integer targetId,
            @NotBlank(message = "Please choose a reason.")
            @Pattern(regexp = "BAD_ADVICE|RUDE_BEHAVIOUR|FAKE_POINTS|SPAM|OTHER|NO_CONFIRMATION",
                    message = "This reason is not valid.") String reasonCode,
            @Size(max = 500, message = "The note can be at most 500 characters.") String note) {
    }

    /** Returned after a report is saved, so the screen can show a success message (NFR-2). */
    public record ReportResult(String message, Integer reportId) {
    }
}
