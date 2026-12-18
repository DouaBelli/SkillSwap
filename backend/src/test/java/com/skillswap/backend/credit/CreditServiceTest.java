package com.skillswap.backend.credit;

import com.skillswap.backend.credit.CreditDao.CertificateRow;
import com.skillswap.backend.credit.dto.CreditDtos.CertificateFile;
import com.skillswap.backend.credit.dto.CreditDtos.CreditSummary;
import com.skillswap.backend.request.ApiException;
import com.skillswap.backend.request.RequestReadDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Tests of My credits and certificates. The DAOs are mocks; the PDF generator is the real one. */
class CreditServiceTest {

    static final int VOLUNTEER = 1;
    static final int OTHER = 2;
    static final int ADMIN = 99;
    static final int CERTIFICATE = 5;   // the 10-credit certificate of VOLUNTEER

    private CreditDao dao;
    private CreditService service;

    @BeforeEach
    void setUp() {
        dao = mock(CreditDao.class);
        RequestReadDao users = mock(RequestReadDao.class);
        when(users.isActiveStudent(anyInt())).thenAnswer(inv -> !Integer.valueOf(ADMIN).equals(inv.getArgument(0)));
        when(dao.history(anyInt())).thenReturn(List.of());
        when(dao.certificates(anyInt())).thenReturn(List.of());
        when(dao.nextMilestone(anyInt())).thenAnswer(inv -> {
            int total = inv.getArgument(0);
            return List.of(10, 25, 50).stream().filter(m -> m > total).findFirst();
        });
        when(dao.findCertificate(anyInt())).thenAnswer(inv -> (Integer) inv.getArgument(0) == CERTIFICATE
                ? Optional.of(new CertificateRow(CERTIFICATE, VOLUNTEER, "Demo Volunteer",
                        "Volunteer Certificate - 10 Credits", 10, OffsetDateTime.parse("2026-12-13T10:00:00Z")))
                : Optional.empty());
        service = new CreditService(dao, users, new CertificatePdfGenerator());
    }

    @Test
    void summary_showsCreditsLeftForTheNextCertificate() {
        when(dao.totalCredits(VOLUNTEER)).thenReturn(7);
        CreditSummary s = service.summary(VOLUNTEER);
        assertEquals(7, s.totalCredits());
        assertEquals(10, s.nextMilestone());
        assertEquals(3, s.creditsToNext());

        when(dao.totalCredits(VOLUNTEER)).thenReturn(10);
        s = service.summary(VOLUNTEER);
        assertEquals(25, s.nextMilestone());
        assertEquals(15, s.creditsToNext());
    }

    @Test
    void summary_afterTheLastCertificate_hasNoNextMilestone() {
        when(dao.totalCredits(VOLUNTEER)).thenReturn(52);
        CreditSummary s = service.summary(VOLUNTEER);
        assertNull(s.nextMilestone());
        assertNull(s.creditsToNext());
    }

    @Test
    void administrator_hasNoCredits() {
        assertError(HttpStatus.FORBIDDEN, () -> service.summary(ADMIN));
        assertError(HttpStatus.FORBIDDEN, () -> service.certificatePdf(ADMIN, CERTIFICATE));
    }

    @Test
    void onlyTheOwner_canDownloadTheCertificate() {
        // the same answer as "does not exist", so certificate ids cannot be guessed
        assertError(HttpStatus.NOT_FOUND, () -> service.certificatePdf(OTHER, CERTIFICATE));
    }

    @Test
    void unknownCertificate_isNotFound() {
        assertError(HttpStatus.NOT_FOUND, () -> service.certificatePdf(VOLUNTEER, 777));
    }

    @Test
    void certificatePdf_isAValidPdfFile() {
        CertificateFile file = service.certificatePdf(VOLUNTEER, CERTIFICATE);
        assertEquals("skillswap-certificate-10-credits.pdf", file.fileName());
        String start = new String(file.content(), 0, 5, StandardCharsets.US_ASCII);
        assertEquals("%PDF-", start);
        assertTrue(file.content().length > 500);
    }

    private static void assertError(HttpStatus expected, Runnable action) {
        ApiException e = assertThrows(ApiException.class, action::run);
        assertEquals(expected, e.getStatus(), e.getMessage());
    }
}
