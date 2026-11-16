package io.skillgap.backend.account.service;

import io.skillgap.backend.account.repository.UserAccountRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AccountSecurityService {

    private final UserAccountRepository userAccountRepository;

    @Transactional(readOnly = true)
    public Optional<AccountSecurityState> findSecurityState(Long userId) {
        return userAccountRepository.findById(userId)
                .map(user -> new AccountSecurityState(user.getRole(), user.getSecurityVersion()));
    }
}
