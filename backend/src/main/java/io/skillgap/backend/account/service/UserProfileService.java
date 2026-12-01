package io.skillgap.backend.account.service;

import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.account.web.dto.UserResponse;
import io.skillgap.backend.authentication.service.AuthenticationFailedException;
import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.service.FrameworkService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final UserAccountRepository userAccountRepository;
    private final FrameworkService frameworkService;

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String subject) {
        long userId = parseUserId(subject);
        return userAccountRepository.findById(userId)
                .map(UserResponse::from)
                .orElseThrow(AuthenticationFailedException::new);
    }

    @Transactional(readOnly = true)
    public Long requireSelectedTargetJobId(String subject) {
        long userId = parseUserId(subject);
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(AuthenticationFailedException::new);
        return selectedTargetJobId(user);
    }

    @Transactional
    public Long requireSelectedTargetJobIdForAssessmentStart(String subject) {
        long userId = parseUserId(subject);
        UserAccount user = userAccountRepository.findForAssessmentStart(userId)
                .orElseThrow(AuthenticationFailedException::new);
        return selectedTargetJobId(user);
    }

    private Long selectedTargetJobId(UserAccount user) {
        if (user.getRole() != UserRole.LEARNER) {
            throw new AccessDeniedException("Only learners can start an assessment");
        }
        if (user.getTargetJobId() == null) {
            throw new IllegalArgumentException("Select a target profession before starting an assessment");
        }
        return user.getTargetJobId();
    }

    @Transactional
    public UserResponse selectTargetJob(String subject, Long jobId) {
        long userId = parseUserId(subject);
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(AuthenticationFailedException::new);

        if (user.getRole() != UserRole.LEARNER) {
            throw new AccessDeniedException("Only learners can select a target profession");
        }

        Job job = frameworkService.requireActiveJobForSelection(jobId);
        user.selectTargetJob(job);
        return UserResponse.from(user);
    }

    private long parseUserId(String subject) {
        try {
            return Long.parseLong(subject);
        } catch (NumberFormatException exception) {
            throw new AuthenticationFailedException();
        }
    }
}
