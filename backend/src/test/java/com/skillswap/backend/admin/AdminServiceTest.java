package com.skillswap.backend.admin;

import com.skillswap.backend.admin.AdminDao.BlockState;
import com.skillswap.backend.admin.AdminDao.ReportState;
import com.skillswap.backend.admin.dto.AdminDtos.ReportView;
import com.skillswap.backend.request.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Tests of moderation (FR-20, FR-21). The DAO is a mock, so these tests run without a database. */
class AdminServiceTest {

    static final int ADMIN = 99;
    static final int OTHER_ADMIN = 98;
    static final int STUDENT = 2;
    static final int VOLUNTEER = 1;
    static final int OFFER = 10;

    static final int OFFER_REPORT = 1;      // OPEN, about offer 10 of VOLUNTEER
    static final int USER_REPORT = 2;       // OPEN, about the user VOLUNTEER
    static final int RESOLVED_REPORT = 3;   // already RESOLVED
    static final int ADMIN_REPORT = 4;      // OPEN, about an administrator (should never happen)
    static final int ACTIVE_BLOCK = 7;
    static final int OLD_BLOCK = 8;

    private AdminDao dao;
    private AdminService service;

    @BeforeEach
    void setUp() {
        dao = mock(AdminDao.class);
        when(dao.isAdmin(anyInt())).thenAnswer(inv -> {
            int id = inv.getArgument(0);
            return id == ADMIN || id == OTHER_ADMIN;
        });
        when(dao.lockReport(anyInt())).thenAnswer(inv -> switch ((Integer) inv.getArgument(0)) {
            case OFFER_REPORT -> Optional.of(new ReportState(OFFER_REPORT, "OPEN", OFFER, VOLUNTEER));
            case USER_REPORT -> Optional.of(new ReportState(USER_REPORT, "OPEN", null, VOLUNTEER));
            case RESOLVED_REPORT -> Optional.of(new ReportState(RESOLVED_REPORT, "RESOLVED", null, VOLUNTEER));
            case ADMIN_REPORT -> Optional.of(new ReportState(ADMIN_REPORT, "OPEN", null, OTHER_ADMIN));
            default -> Optional.empty();
        });
        when(dao.findReport(anyInt())).thenAnswer(inv -> Optional.of(view(inv.getArgument(0))));
        when(dao.lockBlock(anyInt())).thenAnswer(inv -> switch ((Integer) inv.getArgument(0)) {
            case ACTIVE_BLOCK -> Optional.of(new BlockState(ACTIVE_BLOCK, true));
            case OLD_BLOCK -> Optional.of(new BlockState(OLD_BLOCK, false));
            default -> Optional.empty();
        });
        service = new AdminService(dao);
    }

    @Test
    void onlyTheAdministrator_canModerate() {
        assertError(HttpStatus.FORBIDDEN, () -> service.reports(STUDENT, "OPEN"));
        assertError(HttpStatus.FORBIDDEN, () -> service.resolve(STUDENT, OFFER_REPORT, "DISMISSED", "ok"));
        assertError(HttpStatus.FORBIDDEN, () -> service.blocks(STUDENT));
        assertError(HttpStatus.FORBIDDEN, () -> service.unblock(STUDENT, ACTIVE_BLOCK, "ok"));
        verify(dao, never()).markResolved(anyInt(), anyString(), anyString(), anyInt());
    }

    @Test
    void reports_areOpenByDefault_orResolved() {
        when(dao.findReports("OPEN")).thenReturn(List.of(view(OFFER_REPORT)));
        assertEquals(1, service.reports(ADMIN, null).size());
        service.reports(ADMIN, "resolved");
        verify(dao).findReports("RESOLVED");
        assertError(HttpStatus.BAD_REQUEST, () -> service.reports(ADMIN, "ALL"));
    }

    @Test
    void everyDecision_needsANote() {
        assertError(HttpStatus.BAD_REQUEST, () -> service.resolve(ADMIN, OFFER_REPORT, "DISMISSED", "   "));
        assertError(HttpStatus.BAD_REQUEST, () -> service.resolve(ADMIN, OFFER_REPORT, "DISMISSED", null));
        verify(dao, never()).markResolved(anyInt(), anyString(), anyString(), anyInt());
    }

    @Test
    void dismiss_onlyClosesTheReport() {
        service.resolve(ADMIN, OFFER_REPORT, "DISMISSED", "  Not a problem  ");
        verify(dao).markResolved(OFFER_REPORT, "DISMISSED", "Not a problem", ADMIN);
        verify(dao, never()).hideOffer(anyInt());
        verify(dao, never()).insertBlock(anyInt(), anyInt(), anyInt(), anyString());
    }

    @Test
    void hideOffer_onlyForAReportAboutAnOffer() {
        assertError(HttpStatus.BAD_REQUEST, () -> service.resolve(ADMIN, USER_REPORT, "OFFER_HIDDEN", "spam"));
        verify(dao, never()).hideOffer(anyInt());

        service.resolve(ADMIN, OFFER_REPORT, "OFFER_HIDDEN", "Wrong advice");
        verify(dao).hideOffer(OFFER);
        verify(dao).markResolved(OFFER_REPORT, "OFFER_HIDDEN", "Wrong advice", ADMIN);
    }

    @Test
    void blockUser_isNotDoneTwice() {
        service.resolve(ADMIN, USER_REPORT, "USER_BLOCKED", "Rude");
        verify(dao).insertBlock(VOLUNTEER, ADMIN, USER_REPORT, "Rude");

        when(dao.isUserBlocked(VOLUNTEER)).thenReturn(true);
        service.resolve(ADMIN, OFFER_REPORT, "USER_BLOCKED", "Rude again");
        verify(dao, never()).insertBlock(VOLUNTEER, ADMIN, OFFER_REPORT, "Rude again");
        verify(dao).markResolved(OFFER_REPORT, "USER_BLOCKED", "Rude again", ADMIN);   // still resolved
    }

    @Test
    void administrator_cannotBeBlocked() {
        assertError(HttpStatus.BAD_REQUEST, () -> service.resolve(ADMIN, ADMIN_REPORT, "USER_BLOCKED", "x"));
        verify(dao, never()).insertBlock(anyInt(), anyInt(), anyInt(), anyString());
    }

    @Test
    void resolvedOrUnknownReport_cannotBeResolvedAgain() {
        assertError(HttpStatus.CONFLICT, () -> service.resolve(ADMIN, RESOLVED_REPORT, "DISMISSED", "again"));
        assertError(HttpStatus.NOT_FOUND, () -> service.resolve(ADMIN, 777, "DISMISSED", "x"));
        assertError(HttpStatus.BAD_REQUEST, () -> service.resolve(ADMIN, USER_REPORT, "DELETE_USER", "x"));
        verify(dao, never()).markResolved(anyInt(), anyString(), anyString(), anyInt());
    }

    @Test
    void unblock_needsAReason_andAnActiveBlock() {
        assertError(HttpStatus.BAD_REQUEST, () -> service.unblock(ADMIN, ACTIVE_BLOCK, " "));
        assertError(HttpStatus.CONFLICT, () -> service.unblock(ADMIN, OLD_BLOCK, "Mistake"));
        assertError(HttpStatus.NOT_FOUND, () -> service.unblock(ADMIN, 777, "Mistake"));
        verify(dao, never()).unblock(anyInt(), anyInt(), anyString());

        service.unblock(ADMIN, ACTIVE_BLOCK, "  Blocked by mistake  ");
        verify(dao).unblock(ACTIVE_BLOCK, ADMIN, "Blocked by mistake");
    }

    private static ReportView view(int id) {
        return new ReportView(id, "SPAM", null, "OPEN", null, STUDENT, "Student", VOLUNTEER, "Volunteer",
                false, "USER", null, null, null, null, null, null, null, null, null);
    }

    private static void assertError(HttpStatus expected, Runnable action) {
        ApiException e = assertThrows(ApiException.class, action::run);
        assertEquals(expected, e.getStatus(), e.getMessage());
    }
}
