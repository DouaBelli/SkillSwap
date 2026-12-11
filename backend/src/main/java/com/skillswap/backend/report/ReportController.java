package com.skillswap.backend.report;

import com.skillswap.backend.report.dto.ReportDtos.CreateReportBody;
import com.skillswap.backend.report.dto.ReportDtos.ReportResult;
import com.skillswap.backend.request.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Report API. Needs a logged-in student.
 *   POST /api/reports   {type, targetId, reasonCode, note?}   report an offer, a user, or a request
 * The administrator reviews reports with /api/admin/reports.
 */
@RestController
@RequestMapping("/api")
public class ReportController {

    private final ReportService service;
    private final CurrentUserService currentUser;

    public ReportController(ReportService service, CurrentUserService currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @PostMapping("/reports")
    @ResponseStatus(HttpStatus.CREATED)
    public ReportResult create(@Valid @RequestBody CreateReportBody body) {
        Integer id = service.create(currentUser.currentUserId(), body.type(), body.targetId(),
                body.reasonCode(), body.note());
        return new ReportResult("Thank you. Your report was sent to the administrator.", id);
    }
}
