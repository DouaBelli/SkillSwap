package com.skillswap.backend.report;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/** Database access for creating a report. The database triggers are the last safety net. */
@Repository
public class ReportDao {

    /** The people and the state of a request, used to decide who may report what. */
    public record RequestInfo(Integer requesterId, Integer volunteerId, String status, OffsetDateTime performedAt) {
    }

    private final JdbcTemplate jdbc;

    public ReportDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Integer> findOfferOwner(Integer offerId) {
        List<Integer> ids = jdbc.queryForList(
                "SELECT volunteer_id FROM service_offer WHERE offer_id = ?", Integer.class, offerId);
        return ids.stream().findFirst();
    }

    /** Only students are reported as users: the administrator is never the target. */
    public boolean isStudent(Integer userId) {
        Boolean ok = jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM users u JOIN role r ON r.role_id = u.role_id
                               WHERE u.user_id = ? AND r.role_name = 'STUDENT')
                """, Boolean.class, userId);
        return Boolean.TRUE.equals(ok);
    }

    public Optional<RequestInfo> findRequest(Integer requestId) {
        return jdbc.query("""
                SELECT sr.requester_id, so.volunteer_id, sr.status, sr.performed_at
                FROM service_request sr JOIN service_offer so ON so.offer_id = sr.offer_id
                WHERE sr.request_id = ?
                """,
                (rs, i) -> new RequestInfo(rs.getInt("requester_id"), rs.getInt("volunteer_id"),
                        rs.getString("status"), rs.getObject("performed_at", OffsetDateTime.class)),
                requestId).stream().findFirst();
    }

    /** The same item cannot be reported twice by the same user (matches the unique indexes). */
    public boolean alreadyReported(Integer reporterId, String type, Integer targetId) {
        String sql = switch (type) {
            case "OFFER" -> "SELECT EXISTS (SELECT 1 FROM report WHERE reporter_id = ? AND offer_id = ?)";
            case "REQUEST" -> "SELECT EXISTS (SELECT 1 FROM report WHERE reporter_id = ? AND request_id = ?)";
            default -> """
                    SELECT EXISTS (SELECT 1 FROM report WHERE reporter_id = ? AND reported_user_id = ?
                                   AND offer_id IS NULL AND request_id IS NULL)
                    """;
        };
        return Boolean.TRUE.equals(jdbc.queryForObject(sql, Boolean.class, reporterId, targetId));
    }

    /** Saves the report as OPEN and returns its id. */
    public Integer insert(Integer reporterId, Integer reportedUserId, Integer offerId, Integer requestId,
                          String reasonCode, String note) {
        return jdbc.queryForObject("""
                INSERT INTO report (reporter_id, reported_user_id, offer_id, request_id, reason_code, note)
                VALUES (?, ?, CAST(? AS INTEGER), CAST(? AS INTEGER), ?, ?)
                RETURNING report_id
                """, Integer.class, reporterId, reportedUserId, offerId, requestId, reasonCode, note);
    }
}
