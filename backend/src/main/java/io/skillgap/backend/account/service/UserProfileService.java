package io.skillgap.backend.account.service;

import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.authentication.service.AuthenticationFailedException;
import io.skillgap.backend.authentication.web.dto.UserResponse;
import org.springframework.stereotype.Service;

@Service
public class UserProfileService {

    private final UserAccountRepository userAccountRepository;

    public UserProfileService(UserAccountRepository userAccountRepository) {
        this.userAccountRepository = userAccountRepository;
    }

    public UserResponse getCurrentUser(String subject) {
        long userId;
        try {
            userId = Long.parseLong(subject);
        } catch (NumberFormatException exception) {
            throw new AuthenticationFailedException();
        }
        return userAccountRepository.findById(userId)
                .map(UserResponse::from)
                .orElseThrow(AuthenticationFailedException::new);
    }
}
