package com.skillswap.backend.credit;

import com.skillswap.backend.credit.dto.CreditDtos.CertificateFile;
import com.skillswap.backend.credit.dto.CreditDtos.CreditSummary;
import com.skillswap.backend.request.CurrentUserService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Credits and certificates API. All endpoints need a logged-in student.
 *   GET /api/credits/summary            total, next milestone, history, certificates
 *   GET /api/certificates/{id}/pdf      download one of my certificates as a PDF
 * (GET /api/credits/me already exists in ServiceRequestController and still works.)
 */
@RestController
@RequestMapping("/api")
public class CreditController {

    private final CreditService service;
    private final CurrentUserService currentUser;

    public CreditController(CreditService service, CurrentUserService currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping("/credits/summary")
    public CreditSummary summary() {
        return service.summary(currentUser.currentUserId());
    }

    @GetMapping("/certificates/{id}/pdf")
    public ResponseEntity<byte[]> downloadCertificate(@PathVariable Integer id) {
        CertificateFile file = service.certificatePdf(currentUser.currentUserId(), id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.fileName()).build().toString())
                .body(file.content());
    }
}
