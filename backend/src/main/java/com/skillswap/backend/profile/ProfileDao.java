package com.skillswap.backend.profile;

import com.skillswap.backend.profile.dto.ProfileDtos.ProfileOffer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Read-only queries of the public profile. They use the views v_user_profile and v_user_rating,
 * which never return the e-mail or a single rating.
 */
@Repository
public class ProfileDao {

    /** One row of v_user_profile plus the number of ratings. */
    public record ProfileRow(Integer userId, String fullName, String department, int yearOfStudy,
                             int totalCredits, BigDecimal averageRating, int ratingCount, int activeOffers) {
    }

    private final JdbcTemplate jdbc;

    public ProfileDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Only students have a profile: an administrator is not found. */
    public Optional<ProfileRow> findStudentProfile(Integer userId) {
        return jdbc.query("""
                SELECT p.user_id, p.full_name, p.department, p.year_of_study, p.total_credits,
                       p.average_rating, r.rating_count, p.active_offers
                FROM v_user_profile p
                JOIN v_user_rating r ON r.user_id = p.user_id
                JOIN users u         ON u.user_id = p.user_id
                JOIN role ro         ON ro.role_id = u.role_id
                WHERE p.user_id = ? AND ro.role_name = 'STUDENT'
                """,
                (rs, i) -> new ProfileRow(
                        rs.getInt("user_id"), rs.getString("full_name"), rs.getString("department"),
                        rs.getInt("year_of_study"), rs.getInt("total_credits"),
                        rs.getBigDecimal("average_rating"), rs.getInt("rating_count"),
                        rs.getInt("active_offers")),
                userId).stream().findFirst();
    }

    /** The student's ACTIVE offers, newest first. */
    public List<ProfileOffer> activeOffers(Integer userId) {
        return jdbc.query("""
                SELECT so.offer_id, so.title, c.name AS category_name
                FROM service_offer so
                JOIN category c ON c.category_id = so.category_id
                WHERE so.volunteer_id = ? AND so.status = 'ACTIVE'
                ORDER BY so.created_at DESC, so.offer_id DESC
                """,
                (rs, i) -> new ProfileOffer(rs.getInt("offer_id"), rs.getString("title"),
                        rs.getString("category_name")),
                userId);
    }
}
