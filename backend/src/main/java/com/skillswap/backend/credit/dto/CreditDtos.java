package com.skillswap.backend.credit.dto;

import java.time.OffsetDateTime;
import java.util.List;

/** Response bodies of the credits and certificates API. */
public final class CreditDtos {

    private CreditDtos() {
    }

    /** One credit the volunteer earned. No rating is shown here (NFR-7). */
    public record HistoryItem(
            Integer transactionId,
            Integer requestId,
            String offerTitle,
            String studentName,
            int credits,
            OffsetDateTime earnedAt) {
    }

    /** One certificate the volunteer earned. */
    public record CertificateItem(
            Integer certificateId,
            Integer milestoneId,
            String title,
            int creditsRequired,
            OffsetDateTime issuedAt) {
    }

    /**
     * Everything the "My credits and certificates" screen needs in one call.
     *
     * nextMilestone = credits needed for the next certificate (null when all are earned)
     * creditsToNext = how many more credits are needed to reach it (null when all are earned)
     */
    public record CreditSummary(
            int totalCredits,
            Integer nextMilestone,
            Integer creditsToNext,
            List<HistoryItem> history,
            List<CertificateItem> certificates) {
    }

    /** A generated certificate PDF and the file name to save it under. */
    public record CertificateFile(String fileName, byte[] content) {
    }
}
