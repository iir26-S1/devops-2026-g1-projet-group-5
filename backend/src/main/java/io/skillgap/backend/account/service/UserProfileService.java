package io.skillgap.backend.account.service;

import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.account.web.dto.UserResponse;
import io.skillgap.backend.authentication.service.AuthenticationFailedException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final UserAccountRepository userAccountRepository;

    @Transactional(readOnly = true)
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
