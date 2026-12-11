package com.skillswap.backend.report;

import com.skillswap.backend.report.ReportDao.RequestInfo;
import com.skillswap.backend.request.ApiException;
import com.skillswap.backend.request.RequestReadDao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/**
 * Reporting (FR-19). A student can report an offer, a user, or a request, with a reason.
 * Rules checked here with clear messages (the database repeats them):
 * not yourself, not the same item twice, a request only by its two people,
 * and the no-confirmation report only by the volunteer, 7 days after "Service performed".
 */
@Service
public class ReportService {

    private final ReportDao dao;
    private final RequestReadDao userDao;

    public ReportService(ReportDao dao, RequestReadDao userDao) {
        this.dao = dao;
        this.userDao = userDao;
    }

    @Transactional
    public Integer create(Integer reporterId, String type, Integer targetId, String reasonCode, String note) {
        // Role rule: only students report; the administrator reviews.
        if (!userDao.isActiveStudent(reporterId)) {
            throw ApiException.forbidden("Only students can report a problem.");
        }
        if (type == null || targetId == null || reasonCode == null) {
            throw ApiException.badRequest("Choose what you want to report and a reason.");
        }
        String cleanNote = note == null || note.isBlank() ? null : note.trim();
        if (cleanNote != null && cleanNote.length() > 500) {
            throw ApiException.badRequest("The note can be at most 500 characters.");
        }
        if ("NO_CONFIRMATION".equals(reasonCode) && !"REQUEST".equals(type)) {
            throw ApiException.badRequest("A no-confirmation report must be about a request.");
        }

        Integer reportedUserId;
        Integer offerId = null;
        Integer requestId = null;

        switch (type) {
            case "OFFER" -> {
                reportedUserId = dao.findOfferOwner(targetId)
                        .orElseThrow(() -> ApiException.notFound("This offer does not exist."));
                offerId = targetId;
            }
            case "USER" -> {
                if (!dao.isStudent(targetId)) {
                    throw ApiException.notFound("This user does not exist.");
                }
                reportedUserId = targetId;
            }
            case "REQUEST" -> {
                RequestInfo request = dao.findRequest(targetId)
                        .orElseThrow(() -> ApiException.notFound("This request does not exist."));
                if (reporterId.equals(request.requesterId())) {
                    reportedUserId = request.volunteerId();
                } else if (reporterId.equals(request.volunteerId())) {
                    reportedUserId = request.requesterId();
                } else {
                    throw ApiException.forbidden("You can only report your own requests.");
                }
                requestId = targetId;
                if ("NO_CONFIRMATION".equals(reasonCode)) {
                    checkNoConfirmation(reporterId, request);
                }
            }
            default -> throw ApiException.badRequest("The type must be OFFER, USER or REQUEST.");
        }

        if (reportedUserId.equals(reporterId)) {
            throw ApiException.badRequest("You cannot report yourself.");
        }
        if (dao.alreadyReported(reporterId, type, targetId)) {
            throw ApiException.conflict("You already reported this. The administrator will review it.");
        }
        return dao.insert(reporterId, reportedUserId, offerId, requestId, reasonCode, cleanNote);
    }

    private void checkNoConfirmation(Integer reporterId, RequestInfo request) {
        if (!reporterId.equals(request.volunteerId())) {
            throw ApiException.forbidden("Only the volunteer can report a missing confirmation.");
        }
        if (!"PERFORMED".equals(request.status())) {
            throw ApiException.conflict("A missing confirmation can be reported only while the service is waiting for the student's confirmation.");
        }
        if (request.performedAt() == null || request.performedAt().isAfter(OffsetDateTime.now().minusDays(7))) {
            throw ApiException.conflict("You can report a missing confirmation 7 days after you marked the service as performed.");
        }
    }
}
