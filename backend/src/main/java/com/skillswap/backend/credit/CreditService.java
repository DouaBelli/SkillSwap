package com.skillswap.backend.credit;

import com.skillswap.backend.credit.CreditDao.CertificateRow;
import com.skillswap.backend.credit.dto.CreditDtos.CertificateFile;
import com.skillswap.backend.credit.dto.CreditDtos.CreditSummary;
import com.skillswap.backend.request.ApiException;
import com.skillswap.backend.request.RequestReadDao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * My credits and certificates (FR-16, FR-17). Only reads: credits and certificates are
 * created by database triggers when a student confirms a service, and nobody can edit them.
 */
@Service
public class CreditService {

    private final CreditDao dao;
    private final RequestReadDao userDao;
    private final CertificatePdfGenerator pdf;

    public CreditService(CreditDao dao, RequestReadDao userDao, CertificatePdfGenerator pdf) {
        this.dao = dao;
        this.userDao = userDao;
        this.pdf = pdf;
    }

    @Transactional(readOnly = true)
    public CreditSummary summary(Integer userId) {
        requireStudent(userId);
        int total = dao.totalCredits(userId);
        Integer next = dao.nextMilestone(total).orElse(null);
        Integer toNext = next == null ? null : next - total;
        return new CreditSummary(total, next, toNext, dao.history(userId), dao.certificates(userId));
    }

    @Transactional(readOnly = true)
    public CertificateFile certificatePdf(Integer userId, Integer certificateId) {
        requireStudent(userId);
        CertificateRow c = dao.findCertificate(certificateId)
                .filter(row -> row.ownerId().equals(userId))
                // the same answer for "not yours" and "does not exist", so ids cannot be guessed
                .orElseThrow(() -> ApiException.notFound("This certificate does not exist."));
        byte[] content = pdf.generate(c.ownerName(), c.title(), c.creditsRequired(), c.issuedAt());
        return new CertificateFile("skillswap-certificate-" + c.creditsRequired() + "-credits.pdf", content);
    }

    /** Role rule: the administrator has no credits or certificates. */
    private void requireStudent(Integer userId) {
        if (!userDao.isActiveStudent(userId)) {
            throw ApiException.forbidden("Only students have credits and certificates.");
        }
    }
}
