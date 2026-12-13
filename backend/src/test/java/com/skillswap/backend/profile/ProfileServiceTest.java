package com.skillswap.backend.profile;

import com.skillswap.backend.profile.ProfileDao.ProfileRow;
import com.skillswap.backend.profile.dto.ProfileDtos.ProfileOffer;
import com.skillswap.backend.profile.dto.ProfileDtos.ProfileView;
import com.skillswap.backend.request.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Tests of the public profile (NFR-5, NFR-7). The DAO is a mock. */
class ProfileServiceTest {

    static final int VOLUNTEER = 1;   // 10 ratings
    static final int NEW_STUDENT = 2; // 2 ratings
    static final int ADMIN = 99;      // no profile

    private ProfileDao dao;
    private ProfileService service;

    @BeforeEach
    void setUp() {
        dao = mock(ProfileDao.class);
        when(dao.findStudentProfile(anyInt())).thenAnswer(inv -> switch ((Integer) inv.getArgument(0)) {
            case VOLUNTEER -> Optional.of(new ProfileRow(VOLUNTEER, "Demo Volunteer 1", "Chemical Engineering",
                    4, 10, new BigDecimal("4.60"), 10, 2));
            // the view gives NULL below 3 ratings; a value here checks that the service hides it too
            case NEW_STUDENT -> Optional.of(new ProfileRow(NEW_STUDENT, "Demo Student 2", "Civil Engineering",
                    2, 1, new BigDecimal("5.00"), 2, 0));
            default -> Optional.empty();
        });
        when(dao.activeOffers(anyInt())).thenReturn(List.of());
        when(dao.activeOffers(VOLUNTEER)).thenReturn(List.of(
                new ProfileOffer(10, "Digital logic and Karnaugh maps", "Tools"),
                new ProfileOffer(11, "Help with Data Structures problems", "Academic subjects and sources")));
        service = new ProfileService(dao);
    }

    @Test
    void profile_showsOnlyPublicFields() {
        ProfileView p = service.profile(NEW_STUDENT, VOLUNTEER);
        assertEquals("Demo Volunteer 1", p.fullName());
        assertEquals("Chemical Engineering", p.department());
        assertEquals(4, p.yearOfStudy());
        assertEquals(10, p.totalCredits());
        assertEquals(2, p.activeOffers());
        assertEquals(2, p.offers().size());
        List<String> fields = Arrays.stream(ProfileView.class.getRecordComponents())
                .map(RecordComponent::getName).map(String::toLowerCase).toList();
        assertTrue(fields.stream().noneMatch(f -> f.contains("email") || f.contains("password")), fields.toString());
    }

    @Test
    void averageRating_isHiddenBelowThreeRatings() {
        assertEquals(new BigDecimal("4.60"), service.profile(NEW_STUDENT, VOLUNTEER).averageRating());
        ProfileView p = service.profile(VOLUNTEER, NEW_STUDENT);
        assertNull(p.averageRating());
        assertEquals(2, p.ratingCount());
    }

    @Test
    void ownProfile_isMarked() {
        assertTrue(service.profile(VOLUNTEER, VOLUNTEER).mine());
        assertFalse(service.profile(NEW_STUDENT, VOLUNTEER).mine());
        assertFalse(service.profile(ADMIN, VOLUNTEER).mine());
    }

    @Test
    void administratorOrUnknownUser_hasNoProfile() {
        ApiException e = assertThrows(ApiException.class, () -> service.profile(VOLUNTEER, ADMIN));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
        assertEquals("This user does not exist.", e.getMessage());
        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ApiException.class, () -> service.profile(VOLUNTEER, 777)).getStatus());
    }
}
