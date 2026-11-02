package io.skillgap.backend.authentication.service;

import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.authentication.web.dto.RegisterRequest;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void register(RegisterRequest request) {
        String normalizedEmail = request.email().strip().toLowerCase(Locale.ROOT);
        String passwordHash = passwordEncoder.encode(request.password());
        if (userAccountRepository.existsByEmail(normalizedEmail)) {
            return;
        }

        UserAccount user = new UserAccount(
                normalizedEmail,
                passwordHash,
                request.fullName().strip(),
                UserRole.LEARNER
        );

        try {
            userAccountRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            if (!userAccountRepository.existsByEmail(normalizedEmail)) {
                throw exception;
            }
        }
    }
}
