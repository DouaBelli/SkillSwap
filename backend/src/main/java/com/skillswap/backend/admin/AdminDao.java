package com.skillswap.backend.admin;

import com.skillswap.backend.admin.dto.AdminDtos.BlockView;
import com.skillswap.backend.admin.dto.AdminDtos.ReportView;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/** Database access of the administrator screens. The database triggers apply the side effects. */
@Repository
public class AdminDao {

    /** The few report fields needed to decide what a resolve may do. */
    public record ReportState(Integer reportId, String status, Integer offerId, Integer reportedUserId) {
    }

    /** The state of a block, to give a clear error before unblocking. */
    public record BlockState(Integer blockId, boolean active) {
    }

    private static final String REPORT_SELECT = """
            SELECT r.report_id, r.reason_code, r.note, r.status, r.created_at,
                   r.reporter_id, rp.full_name AS reporter_name,
                   r.reported_user_id, ru.full_name AS reported_name,
                   EXISTS (SELECT 1 FROM user_block b
                           WHERE b.user_id = r.reported_user_id AND b.unblocked_at IS NULL) AS reported_blocked,
                   r.offer_id, so.title AS offer_title, so.status AS offer_status,
                   r.request_id, sro.title AS request_offer_title,
                   r.resolution_action, r.admin_note, r.reviewed_at, adm.full_name AS reviewed_by_name
            FROM report r
            JOIN users rp ON rp.user_id = r.reporter_id
            JOIN users ru ON ru.user_id = r.reported_user_id
            LEFT JOIN service_offer so   ON so.offer_id    = r.offer_id
            LEFT JOIN service_request sr ON sr.request_id  = r.request_id
            LEFT JOIN service_offer sro  ON sro.offer_id   = sr.offer_id
            LEFT JOIN users adm          ON adm.user_id    = r.reviewed_by
            """;

    private final JdbcTemplate jdbc;

    public AdminDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean isAdmin(Integer userId) {
        Boolean ok = jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM users u JOIN role r ON r.role_id = u.role_id
                               WHERE u.user_id = ? AND r.role_name = 'ADMIN')
                """, Boolean.class, userId);
        return Boolean.TRUE.equals(ok);
    }

    public boolean isUserBlocked(Integer userId) {
        Boolean ok = jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM user_block WHERE user_id = ? AND unblocked_at IS NULL)",
                Boolean.class, userId);
        return Boolean.TRUE.equals(ok);
    }

    /** OPEN reports: oldest first (waiting longest). RESOLVED reports: newest decision first. */
    public List<ReportView> findReports(String status) {
        String order = "OPEN".equals(status)
                ? " WHERE r.status = ? ORDER BY r.created_at ASC, r.report_id ASC"
                : " WHERE r.status = ? ORDER BY r.reviewed_at DESC, r.report_id DESC";
        return jdbc.query(REPORT_SELECT + order, this::mapReport, status);
    }

    public Optional<ReportView> findReport(Integer reportId) {
        return jdbc.query(REPORT_SELECT + " WHERE r.report_id = ?", this::mapReport, reportId)
                .stream().findFirst();
    }

    /** Locks the report row, so two administrators cannot resolve the same report at once. */
    public Optional<ReportState> lockReport(Integer reportId) {
        return jdbc.query("""
                SELECT report_id, status, offer_id, reported_user_id
                FROM report WHERE report_id = ? FOR UPDATE
                """,
                (rs, i) -> new ReportState(rs.getInt("report_id"), rs.getString("status"),
                        (Integer) rs.getObject("offer_id"), rs.getInt("reported_user_id")),
                reportId).stream().findFirst();
    }

    /** Hides an ACTIVE offer. The trigger cancels its PENDING requests. */
    public void hideOffer(Integer offerId) {
        jdbc.update("UPDATE service_offer SET status = 'HIDDEN' WHERE offer_id = ? AND status = 'ACTIVE'", offerId);
    }

    /** Inserts the block. The triggers cancel active requests and hide the user's offers. */
    public void insertBlock(Integer userId, Integer adminId, Integer reportId, String reason) {
        jdbc.update("INSERT INTO user_block (user_id, blocked_by, report_id, reason) VALUES (?, ?, ?, ?)",
                userId, adminId, reportId, reason);
    }

    public void markResolved(Integer reportId, String action, String note, Integer adminId) {
        jdbc.update("""
                UPDATE report
                   SET status = 'RESOLVED', resolution_action = ?, admin_note = ?,
                       reviewed_by = ?, reviewed_at = now()
                 WHERE report_id = ? AND status = 'OPEN'
                """, action, note, adminId, reportId);
    }

    /** Active blocks, newest first. */
    public List<BlockView> findActiveBlocks() {
        return jdbc.query("""
                SELECT b.block_id, b.user_id, u.full_name AS user_name, b.reason, b.report_id,
                       b.blocked_at, a.full_name AS blocked_by_name
                FROM user_block b
                JOIN users u ON u.user_id = b.user_id
                JOIN users a ON a.user_id = b.blocked_by
                WHERE b.unblocked_at IS NULL
                ORDER BY b.blocked_at DESC, b.block_id DESC
                """,
                (rs, i) -> new BlockView(
                        rs.getInt("block_id"), rs.getInt("user_id"), rs.getString("user_name"),
                        rs.getString("reason"), (Integer) rs.getObject("report_id"),
                        rs.getObject("blocked_at", OffsetDateTime.class), rs.getString("blocked_by_name")));
    }

    public Optional<BlockState> lockBlock(Integer blockId) {
        return jdbc.query("SELECT block_id, unblocked_at IS NULL AS active FROM user_block WHERE block_id = ? FOR UPDATE",
                (rs, i) -> new BlockState(rs.getInt("block_id"), rs.getBoolean("active")),
                blockId).stream().findFirst();
    }

    /** Ends the block. The trigger shows the offers hidden by the block again. */
    public void unblock(Integer blockId, Integer adminId, String reason) {
        jdbc.update("""
                UPDATE user_block
                   SET unblocked_at = now(), unblocked_by = ?, unblock_reason = ?
                 WHERE block_id = ? AND unblocked_at IS NULL
                """, adminId, reason, blockId);
    }

    private ReportView mapReport(ResultSet rs, int i) throws SQLException {
        Integer offerId = (Integer) rs.getObject("offer_id");
        Integer requestId = (Integer) rs.getObject("request_id");
        String target = offerId != null ? "OFFER" : requestId != null ? "REQUEST" : "USER";
        return new ReportView(
                rs.getInt("report_id"), rs.getString("reason_code"), rs.getString("note"),
                rs.getString("status"), rs.getObject("created_at", OffsetDateTime.class),
                rs.getInt("reporter_id"), rs.getString("reporter_name"),
                rs.getInt("reported_user_id"), rs.getString("reported_name"),
                rs.getBoolean("reported_blocked"), target,
                offerId, rs.getString("offer_title"), rs.getString("offer_status"),
                requestId, rs.getString("request_offer_title"),
                rs.getString("resolution_action"), rs.getString("admin_note"),
                rs.getObject("reviewed_at", OffsetDateTime.class), rs.getString("reviewed_by_name"));
    }
}
