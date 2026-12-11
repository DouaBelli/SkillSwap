package com.skillswap.backend.admin;

import com.skillswap.backend.admin.AdminDao.BlockState;
import com.skillswap.backend.admin.AdminDao.ReportState;
import com.skillswap.backend.admin.dto.AdminDtos.BlockView;
import com.skillswap.backend.admin.dto.AdminDtos.ReportView;
import com.skillswap.backend.request.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Moderation (FR-20, FR-21): the administrator reviews each report and dismisses it,
 * hides the offer, or blocks the user; a wrong block can be reversed.
 * The database triggers do the side effects (cancel requests, hide or show offers),
 * so the rules of Section 3 hold even without this class.
 */
@Service
public class AdminService {

    private final AdminDao dao;

    public AdminService(AdminDao dao) {
        this.dao = dao;
    }

    @Transactional(readOnly = true)
    public List<ReportView> reports(Integer adminId, String status) {
        requireAdmin(adminId);
        String wanted = status == null || status.isBlank() ? "OPEN" : status.trim().toUpperCase();
        if (!wanted.equals("OPEN") && !wanted.equals("RESOLVED")) {
            throw ApiException.badRequest("The status must be OPEN or RESOLVED.");
        }
        return dao.findReports(wanted);
    }

    @Transactional
    public ReportView resolve(Integer adminId, Integer reportId, String action, String note) {
        requireAdmin(adminId);
        String cleanNote = note == null ? "" : note.trim();
        if (cleanNote.isEmpty()) {
            throw ApiException.badRequest("Please write a short note for your decision.");
        }
        ReportState report = dao.lockReport(reportId)
                .orElseThrow(() -> ApiException.notFound("This report does not exist."));
        if (!"OPEN".equals(report.status())) {
            throw ApiException.conflict("This report was already resolved.");
        }

        switch (action == null ? "" : action) {
            case "DISMISSED" -> {
                // nothing else to do
            }
            case "OFFER_HIDDEN" -> {
                if (report.offerId() == null) {
                    throw ApiException.badRequest("Only a report about an offer can hide an offer.");
                }
                dao.hideOffer(report.offerId());
            }
            case "USER_BLOCKED" -> {
                if (dao.isAdmin(report.reportedUserId())) {
                    throw ApiException.badRequest("An administrator cannot be blocked.");
                }
                // A user who is already blocked is not blocked twice; the report is still resolved.
                if (!dao.isUserBlocked(report.reportedUserId())) {
                    dao.insertBlock(report.reportedUserId(), adminId, reportId, cleanNote);
                }
            }
            default -> throw ApiException.badRequest("The decision must be DISMISSED, OFFER_HIDDEN or USER_BLOCKED.");
        }

        dao.markResolved(reportId, action, cleanNote, adminId);
        return dao.findReport(reportId)
                .orElseThrow(() -> ApiException.notFound("This report does not exist."));
    }

    @Transactional(readOnly = true)
    public List<BlockView> blocks(Integer adminId) {
        requireAdmin(adminId);
        return dao.findActiveBlocks();
    }

    @Transactional
    public void unblock(Integer adminId, Integer blockId, String reason) {
        requireAdmin(adminId);
        String cleanReason = reason == null ? "" : reason.trim();
        if (cleanReason.isEmpty()) {
            throw ApiException.badRequest("Please give a reason for unblocking.");
        }
        BlockState block = dao.lockBlock(blockId)
                .orElseThrow(() -> ApiException.notFound("This block does not exist."));
        if (!block.active()) {
            throw ApiException.conflict("This user is already unblocked.");
        }
        dao.unblock(blockId, adminId, cleanReason);
    }

    /** Role rule: only the administrator moderates. SecurityConfig checks it too. */
    private void requireAdmin(Integer userId) {
        if (!dao.isAdmin(userId)) {
            throw ApiException.forbidden("Only an administrator can do this.");
        }
    }
}
