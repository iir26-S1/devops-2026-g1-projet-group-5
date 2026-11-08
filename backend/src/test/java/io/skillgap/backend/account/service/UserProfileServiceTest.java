package io.skillgap.backend.account.service;

import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.account.web.dto.UserResponse;
import io.skillgap.backend.authentication.service.AuthenticationFailedException;
import io.skillgap.backend.common.error.InactiveResourceException;
import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.service.FrameworkService;
import jakarta.persistence.EntityNotFoundException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserProfileServiceTest {

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private FrameworkService frameworkService;

    @InjectMocks
    private UserProfileService userProfileService;

    private UserAccount learner;
    private Job activeJob;

    @BeforeEach
    void setUp() {
        learner = new UserAccount("learner@skillgap.io", "hashedPass", "Learner User", UserRole.LEARNER);
        ReflectionTestUtils.setField(learner, "id", 10L);

        activeJob = new Job("DevOps Engineer", "Automation and platform operations", "Platform");
        ReflectionTestUtils.setField(activeJob, "id", 1L);
    }

    @Test
    void getCurrentUser_returnsUserResponseWithTargetJobId() {
        learner.selectTargetJob(activeJob);
        when(userAccountRepository.findById(10L)).thenReturn(Optional.of(learner));

        UserResponse response = userProfileService.getCurrentUser("10");

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.email()).isEqualTo("learner@skillgap.io");
        assertThat(response.role()).isEqualTo(UserRole.LEARNER);
        assertThat(response.targetJobId()).isEqualTo(1L);
    }

    @Test
    void getCurrentUser_throwsAuthenticationFailedExceptionWhenUserIdInvalid() {
        assertThatThrownBy(() -> userProfileService.getCurrentUser("invalid"))
                .isInstanceOf(AuthenticationFailedException.class);
    }

    @Test
    void getCurrentUser_throwsAuthenticationFailedExceptionWhenUserNotFound() {
        when(userAccountRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userProfileService.getCurrentUser("99"))
                .isInstanceOf(AuthenticationFailedException.class);
    }

    @Test
    void selectTargetJob_successfullySelectsActiveJob() {
        when(userAccountRepository.findById(10L)).thenReturn(Optional.of(learner));
        when(frameworkService.requireActiveJobForSelection(1L)).thenReturn(activeJob);

        UserResponse response = userProfileService.selectTargetJob("10", 1L);

        assertThat(response.targetJobId()).isEqualTo(1L);
        assertThat(learner.getTargetJobId()).isEqualTo(1L);
        verify(frameworkService).requireActiveJobForSelection(1L);
    }

    @Test
    void selectTargetJob_replacesExistingTarget() {
        Job previousJob = new Job("Backend Engineer", "API services", "Backend");
        ReflectionTestUtils.setField(previousJob, "id", 2L);
        learner.selectTargetJob(previousJob);

        when(userAccountRepository.findById(10L)).thenReturn(Optional.of(learner));
        when(frameworkService.requireActiveJobForSelection(1L)).thenReturn(activeJob);

        UserResponse response = userProfileService.selectTargetJob("10", 1L);

        assertThat(response.targetJobId()).isEqualTo(1L);
        assertThat(learner.getTargetJobId()).isEqualTo(1L);
    }

    @Test
    void selectTargetJob_isIdempotentWhenSelectingSameJob() {
        learner.selectTargetJob(activeJob);
        when(userAccountRepository.findById(10L)).thenReturn(Optional.of(learner));
        when(frameworkService.requireActiveJobForSelection(1L)).thenReturn(activeJob);

        UserResponse response = userProfileService.selectTargetJob("10", 1L);

        assertThat(response.targetJobId()).isEqualTo(1L);
    }

    @Test
    void selectTargetJob_throwsForbiddenWhenUserIsNotLearner() {
        UserAccount admin = new UserAccount("admin@skillgap.io", "hashedPass", "Admin User", UserRole.ADMIN);
        ReflectionTestUtils.setField(admin, "id", 5L);
        when(userAccountRepository.findById(5L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> userProfileService.selectTargetJob("5", 1L))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("Only learners can select a target profession");
    }

    @Test
    void selectTargetJob_throwsNotFoundWhenJobDoesNotExist() {
        when(userAccountRepository.findById(10L)).thenReturn(Optional.of(learner));
        when(frameworkService.requireActiveJobForSelection(999L))
                .thenThrow(new EntityNotFoundException("Profession not found"));

        assertThatThrownBy(() -> userProfileService.selectTargetJob("10", 999L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Profession not found");
    }

    @Test
    void selectTargetJob_throwsConflictWhenJobIsInactive() {
        when(userAccountRepository.findById(10L)).thenReturn(Optional.of(learner));
        when(frameworkService.requireActiveJobForSelection(1L))
                .thenThrow(new InactiveResourceException("Profession is inactive and cannot be selected as a target"));

        assertThatThrownBy(() -> userProfileService.selectTargetJob("10", 1L))
                .isInstanceOf(InactiveResourceException.class)
                .hasMessage("Profession is inactive and cannot be selected as a target");
    }

    @Test
    void selectTargetJob_throwsAuthenticationFailedExceptionWhenSubjectIsInvalid() {
        assertThatThrownBy(() -> userProfileService.selectTargetJob("invalid", 1L))
                .isInstanceOf(AuthenticationFailedException.class);
    }
}

