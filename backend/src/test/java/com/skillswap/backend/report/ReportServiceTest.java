package com.skillswap.backend.report;

import com.skillswap.backend.report.ReportDao.RequestInfo;
import com.skillswap.backend.request.ApiException;
import com.skillswap.backend.request.RequestReadDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Tests of reporting (FR-19). The DAOs are mocks, so these tests run without a database. */
class ReportServiceTest {

    static final int VOLUNTEER = 1;   // owns offer 10, volunteer of requests 20 and 21
    static final int STUDENT = 2;     // requester of requests 20 and 21
    static final int OTHER = 3;
    static final int ADMIN = 99;
    static final int OFFER = 10;
    static final int REQUEST = 20;          // PERFORMED 8 days ago
    static final int RECENT_REQUEST = 21;   // PERFORMED 2 days ago

    private ReportDao dao;
    private ReportService service;

    @BeforeEach
    void setUp() {
        dao = mock(ReportDao.class);
        RequestReadDao users = mock(RequestReadDao.class);
        when(users.isActiveStudent(anyInt())).thenAnswer(inv -> !Integer.valueOf(ADMIN).equals(inv.getArgument(0)));
        when(dao.isStudent(anyInt())).thenAnswer(inv -> !Integer.valueOf(ADMIN).equals(inv.getArgument(0)));
        when(dao.findOfferOwner(anyInt())).thenAnswer(inv ->
                (Integer) inv.getArgument(0) == OFFER ? Optional.of(VOLUNTEER) : Optional.empty());
        when(dao.findRequest(anyInt())).thenAnswer(inv -> {
            int id = inv.getArgument(0);
            if (id == REQUEST) return Optional.of(new RequestInfo(STUDENT, VOLUNTEER, "PERFORMED",
                    OffsetDateTime.now().minusDays(8)));
            if (id == RECENT_REQUEST) return Optional.of(new RequestInfo(STUDENT, VOLUNTEER, "PERFORMED",
                    OffsetDateTime.now().minusDays(2)));
            return Optional.empty();
        });
        when(dao.insert(anyInt(), anyInt(), any(), any(), anyString(), any())).thenReturn(500);
        service = new ReportService(dao, users);
    }

    @Test
    void reportingAnOffer_reportsItsVolunteer() {
        assertEquals(500, service.create(STUDENT, "OFFER", OFFER, "BAD_ADVICE", "  Wrong formula  "));
        verify(dao).insert(STUDENT, VOLUNTEER, OFFER, null, "BAD_ADVICE", "Wrong formula");
    }

    @Test
    void reportingARequest_reportsTheOtherPerson() {
        service.create(STUDENT, "REQUEST", REQUEST, "RUDE_BEHAVIOUR", null);
        verify(dao).insert(STUDENT, VOLUNTEER, null, REQUEST, "RUDE_BEHAVIOUR", null);
        service.create(VOLUNTEER, "REQUEST", RECENT_REQUEST, "SPAM", null);
        verify(dao).insert(VOLUNTEER, STUDENT, null, RECENT_REQUEST, "SPAM", null);
    }

    @Test
    void cannotReportYourself() {
        assertError(HttpStatus.BAD_REQUEST, () -> service.create(VOLUNTEER, "OFFER", OFFER, "SPAM", null));
        assertError(HttpStatus.BAD_REQUEST, () -> service.create(STUDENT, "USER", STUDENT, "SPAM", null));
        verifyNothingSaved();
    }

    @Test
    void cannotReportTheSameItemTwice() {
        when(dao.alreadyReported(STUDENT, "OFFER", OFFER)).thenReturn(true);
        assertError(HttpStatus.CONFLICT, () -> service.create(STUDENT, "OFFER", OFFER, "SPAM", null));
        verifyNothingSaved();
    }

    @Test
    void noteIsAtMost500Characters() {
        assertError(HttpStatus.BAD_REQUEST, () -> service.create(STUDENT, "OFFER", OFFER, "OTHER", "x".repeat(501)));
        verifyNothingSaved();
        service.create(STUDENT, "OFFER", OFFER, "OTHER", "x".repeat(500));
        verify(dao).insert(eq(STUDENT), eq(VOLUNTEER), eq(OFFER), isNull(), eq("OTHER"), eq("x".repeat(500)));
    }

    @Test
    void administratorCannotReport_andCannotBeReported() {
        assertError(HttpStatus.FORBIDDEN, () -> service.create(ADMIN, "OFFER", OFFER, "SPAM", null));
        assertError(HttpStatus.NOT_FOUND, () -> service.create(STUDENT, "USER", ADMIN, "SPAM", null));
        verifyNothingSaved();
    }

    @Test
    void onlyTheTwoPeopleOfARequest_canReportIt() {
        assertError(HttpStatus.FORBIDDEN, () -> service.create(OTHER, "REQUEST", REQUEST, "SPAM", null));
        assertError(HttpStatus.NOT_FOUND, () -> service.create(STUDENT, "REQUEST", 777, "SPAM", null));
        verifyNothingSaved();
    }

    @Test
    void noConfirmation_onlyByTheVolunteer_afterSevenDays() {
        assertError(HttpStatus.FORBIDDEN, () -> service.create(STUDENT, "REQUEST", REQUEST, "NO_CONFIRMATION", null));
        assertError(HttpStatus.CONFLICT, () -> service.create(VOLUNTEER, "REQUEST", RECENT_REQUEST, "NO_CONFIRMATION", null));
        verifyNothingSaved();
        service.create(VOLUNTEER, "REQUEST", REQUEST, "NO_CONFIRMATION", null);
        verify(dao).insert(VOLUNTEER, STUDENT, null, REQUEST, "NO_CONFIRMATION", null);
    }

    @Test
    void noConfirmation_mustBeAboutARequest() {
        assertError(HttpStatus.BAD_REQUEST, () -> service.create(VOLUNTEER, "USER", STUDENT, "NO_CONFIRMATION", null));
        assertError(HttpStatus.BAD_REQUEST, () -> service.create(STUDENT, "OFFER", null, "SPAM", null));
        verifyNothingSaved();
    }

    private void verifyNothingSaved() {
        verify(dao, never()).insert(anyInt(), anyInt(), any(), any(), anyString(), any());
    }

    private static void assertError(HttpStatus expected, Runnable action) {
        ApiException e = assertThrows(ApiException.class, action::run);
        assertEquals(expected, e.getStatus(), e.getMessage());
    }
}
