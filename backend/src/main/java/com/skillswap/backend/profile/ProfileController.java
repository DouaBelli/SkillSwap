package com.skillswap.backend.profile;

import com.skillswap.backend.profile.dto.ProfileDtos.ProfileView;
import com.skillswap.backend.request.CurrentUserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Profile API. Needs a logged-in user (student or administrator).
 *   GET /api/users/{id}/profile    public profile of a student, without the e-mail
 */
@RestController
@RequestMapping("/api/users")
public class ProfileController {

    private final ProfileService service;
    private final CurrentUserService currentUser;

    public ProfileController(ProfileService service, CurrentUserService currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping("/{id}/profile")
    public ProfileView profile(@PathVariable Integer id) {
        return service.profile(currentUser.currentUserId(), id);
    }
}
