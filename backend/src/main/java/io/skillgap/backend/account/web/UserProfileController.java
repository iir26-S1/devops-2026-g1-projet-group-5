package io.skillgap.backend.account.web;

import io.skillgap.backend.account.service.UserProfileService;
import io.skillgap.backend.account.web.dto.TargetJobRequest;
import io.skillgap.backend.account.web.dto.UserResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserProfileController {

    private final UserProfileService userProfileService;

    @GetMapping("/me")
    public UserResponse getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        return userProfileService.getCurrentUser(jwt.getSubject());
    }

    @PutMapping("/me/target-job")
    public UserResponse selectTargetJob(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody TargetJobRequest request
    ) {
        return userProfileService.selectTargetJob(jwt.getSubject(), request.jobId());
    }
}
