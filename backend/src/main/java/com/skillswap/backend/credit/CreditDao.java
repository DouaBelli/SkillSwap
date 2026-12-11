package com.skillswap.backend.credit;

import com.skillswap.backend.credit.dto.CreditDtos.CertificateItem;
import com.skillswap.backend.credit.dto.CreditDtos.HistoryItem;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/** Read-only queries for the credits and certificates screen. Nothing here writes credits (NFR-6). */
@Repository
public class CreditDao {

    /** A certificate with its owner, used to check ownership and to print the PDF. */
    public record CertificateRow(Integer certificateId, Integer ownerId, String ownerName,
                                 String title, int creditsRequired, OffsetDateTime issuedAt) {
    }

    private final JdbcTemplate jdbc;

    public CreditDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Total credits, calculated by the view v_user_credit_balance (never stored). */
    public int totalCredits(Integer userId) {
        List<Integer> rows = jdbc.queryForList(
                "SELECT total_credits FROM v_user_credit_balance WHERE user_id = ?", Integer.class, userId);
        return rows.isEmpty() || rows.get(0) == null ? 0 : rows.get(0);
    }

    /** The smallest certificate milestone above the given total, if any. */
    public Optional<Integer> nextMilestone(int total) {
        List<Integer> rows = jdbc.queryForList(
                "SELECT MIN(credits_required) FROM certificate_milestone WHERE credits_required > ?",
                Integer.class, total);
        return rows.stream().filter(v -> v != null).findFirst();
    }

    /** Credits earned by this volunteer, newest first. */
    public List<HistoryItem> history(Integer userId) {
        return jdbc.query("""
                SELECT ct.transaction_id, ct.request_id, so.title AS offer_title,
                       u.full_name AS student_name, ct.credits, ct.created_at
                FROM credit_transaction ct
                JOIN service_request sr ON sr.request_id = ct.request_id
                JOIN service_offer so   ON so.offer_id   = sr.offer_id
                JOIN users u            ON u.user_id     = sr.requester_id
                WHERE so.volunteer_id = ?
                ORDER BY ct.created_at DESC, ct.transaction_id DESC
                """,
                (rs, i) -> new HistoryItem(
                        rs.getInt("transaction_id"), rs.getInt("request_id"),
                        rs.getString("offer_title"), rs.getString("student_name"),
                        rs.getInt("credits"), rs.getObject("created_at", OffsetDateTime.class)),
                userId);
    }

    /** Certificates of this user, the biggest milestone first. */
    public List<CertificateItem> certificates(Integer userId) {
        return jdbc.query("""
                SELECT c.certificate_id, m.milestone_id, m.title, m.credits_required, c.issued_at
                FROM certificate c
                JOIN certificate_milestone m ON m.milestone_id = c.milestone_id
                WHERE c.user_id = ?
                ORDER BY m.credits_required DESC
                """,
                (rs, i) -> new CertificateItem(
                        rs.getInt("certificate_id"), rs.getInt("milestone_id"),
                        rs.getString("title"), rs.getInt("credits_required"),
                        rs.getObject("issued_at", OffsetDateTime.class)),
                userId);
    }

    public Optional<CertificateRow> findCertificate(Integer certificateId) {
        return jdbc.query("""
                SELECT c.certificate_id, c.user_id, u.full_name, m.title, m.credits_required, c.issued_at
                FROM certificate c
                JOIN certificate_milestone m ON m.milestone_id = c.milestone_id
                JOIN users u                 ON u.user_id      = c.user_id
                WHERE c.certificate_id = ?
                """,
                (rs, i) -> new CertificateRow(
                        rs.getInt("certificate_id"), rs.getInt("user_id"), rs.getString("full_name"),
                        rs.getString("title"), rs.getInt("credits_required"),
                        rs.getObject("issued_at", OffsetDateTime.class)),
                certificateId).stream().findFirst();
    }
}
