package com.skillswap.backend.profile;

import com.skillswap.backend.profile.ProfileDao.ProfileRow;
import com.skillswap.backend.profile.dto.ProfileDtos.ProfileView;
import com.skillswap.backend.request.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Public profile of a student (NFR-5, NFR-7): name, department, year, credits,
 * average rating and active offers. Never the e-mail. Administrators have no profile.
 */
@Service
public class ProfileService {

    /** Below this number of ratings the average is not shown (NFR-7). */
    static final int MIN_RATINGS = 3;

    private final ProfileDao dao;

    public ProfileService(ProfileDao dao) {
        this.dao = dao;
    }

    @Transactional(readOnly = true)
    public ProfileView profile(Integer viewerId, Integer userId) {
        if (userId == null) {
            throw ApiException.notFound("This user does not exist.");
        }
        ProfileRow p = dao.findStudentProfile(userId)
                .orElseThrow(() -> ApiException.notFound("This user does not exist."));
        // The view already hides the average below 3 ratings; checked again here.
        var average = p.ratingCount() >= MIN_RATINGS ? p.averageRating() : null;
        return new ProfileView(p.userId(), p.fullName(), p.department(), p.yearOfStudy(),
                p.totalCredits(), average, p.ratingCount(), p.activeOffers(),
                dao.activeOffers(userId), userId.equals(viewerId));
    }
}
