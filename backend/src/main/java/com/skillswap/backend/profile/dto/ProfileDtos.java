package com.skillswap.backend.profile.dto;

import java.math.BigDecimal;
import java.util.List;

/** Response bodies of the profile API. There is no e-mail field on purpose (NFR-5). */
public final class ProfileDtos {

    private ProfileDtos() {
    }

    /** One active offer shown on the profile. */
    public record ProfileOffer(
            Integer offerId,
            String title,
            String categoryName) {
    }

    /**
     * GET /api/users/{id}/profile
     *
     * averageRating = null while the student has fewer than 3 ratings, so no single rating
     *                 can be traced back to the student who gave it (NFR-7)
     * mine          = true when the logged-in user is looking at their own profile
     *                 (the screen then hides the Report user button)
     */
    public record ProfileView(
            Integer userId,
            String fullName,
            String department,
            int yearOfStudy,
            int totalCredits,
            BigDecimal averageRating,
            int ratingCount,
            int activeOffers,
            List<ProfileOffer> offers,
            boolean mine) {
    }
}
