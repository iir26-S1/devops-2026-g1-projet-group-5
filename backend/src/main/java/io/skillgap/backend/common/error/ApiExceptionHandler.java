package io.skillgap.backend.common.error;

import io.skillgap.backend.account.service.RoleChangeConflictException;
import io.skillgap.backend.assessment.service.AssessmentUnavailableException;
import io.skillgap.backend.authentication.service.AuthenticationFailedException;
import io.skillgap.backend.learningpath.service.CurriculumNotGeneratedException;
import io.skillgap.backend.learningpath.service.CurriculumUnavailableException;
import io.skillgap.backend.learningpath.service.MilestoneUnavailableException;
import io.skillgap.backend.recommendation.client.MlRequestRejectedException;
import io.skillgap.backend.recommendation.client.MlServiceUnavailableException;
import io.skillgap.backend.recommendation.service.LearnerProfileIncompleteException;
import io.skillgap.backend.recommendation.service.NoSkillDeficitException;
import io.skillgap.backend.recommendation.service.SkillAssessmentIncompleteException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolationException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
@Slf4j
public class ApiExceptionHandler {

    @ExceptionHandler(AuthenticationFailedException.class)
    public ResponseEntity<ProblemDetail> handleAuthenticationFailure(
            AuthenticationFailedException exception,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, exception.getMessage());
        problem.setType(URI.create("about:blank"));
        problem.setTitle("Authentication failed");
        problem.setInstance(URI.create(request.getRequestURI()));
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(problem);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {
        if ("loginRequest".equals(exception.getBindingResult().getObjectName())) {
            return handleAuthenticationFailure(new AuthenticationFailedException(), request);
        }

        String detail = exception.getBindingResult().getAllErrors().stream()
                .map(error -> error.getDefaultMessage() == null ? "Invalid request" : error.getDefaultMessage())
                .distinct()
                .sorted()
                .collect(Collectors.joining(" "));

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        problem.setType(URI.create("about:blank"));
        problem.setTitle("Request validation failed");
        if (request != null) {
            problem.setInstance(URI.create(request.getRequestURI()));
        }
        return ResponseEntity.badRequest().body(problem);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraintViolation(
            ConstraintViolationException exception,
            HttpServletRequest request
    ) {
        String detail = exception.getConstraintViolations().stream()
                .map(violation -> violation.getMessage())
                .distinct()
                .sorted()
                .collect(Collectors.joining(" "));
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        problem.setType(URI.create("about:blank"));
        problem.setTitle("Request validation failed");
        problem.setInstance(URI.create(request.getRequestURI()));
        return ResponseEntity.badRequest().body(problem);
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ProblemDetail> handleBinding(
            BindException exception,
            HttpServletRequest request
    ) {
        String detail = exception.getBindingResult().getAllErrors().stream()
                .map(error -> error.getDefaultMessage() == null ? "Invalid request" : error.getDefaultMessage())
                .distinct()
                .sorted()
                .collect(Collectors.joining(" "));

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        problem.setType(URI.create("about:blank"));
        problem.setTitle("Request validation failed");
        if (request != null) {
            problem.setInstance(URI.create(request.getRequestURI()));
        }
        return ResponseEntity.badRequest().body(problem);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleIllegalArgument(
            IllegalArgumentException exception,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
        problem.setType(URI.create("about:blank"));
        problem.setTitle(HttpStatus.BAD_REQUEST.getReasonPhrase());
        if (request != null) {
            problem.setInstance(URI.create(request.getRequestURI()));
        }
        return ResponseEntity.badRequest().body(problem);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
        HandlerMethodValidationException.class})
    public ResponseEntity<ProblemDetail> handleInvalidRequest(HttpServletRequest request) {
        return handleIllegalArgument(new IllegalArgumentException("Request JSON or parameters are invalid."), request);
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleNotFound(
            EntityNotFoundException exception,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problem.setType(URI.create("about:blank"));
        problem.setTitle(HttpStatus.NOT_FOUND.getReasonPhrase());
        if (request != null) {
            problem.setInstance(URI.create(request.getRequestURI()));
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ProblemDetail> handleDuplicateResource(
            DuplicateResourceException exception,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setType(URI.create("about:blank"));
        problem.setTitle(HttpStatus.CONFLICT.getReasonPhrase());
        if (request != null) {
            problem.setInstance(URI.create(request.getRequestURI()));
        }
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(AssessmentUnavailableException.class)
    public ResponseEntity<ProblemDetail> handleAssessmentUnavailable(
            AssessmentUnavailableException exception,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setType(URI.create("about:blank"));
        problem.setTitle("Assessment session unavailable");
        if (request != null) {
            problem.setInstance(URI.create(request.getRequestURI()));
        }
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleConflict(
            DataIntegrityViolationException exception,
            HttpServletRequest request
    ) {
        log.error("Database constraint or data integrity violation: {}", exception.getMessage(), exception);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "A resource conflict occurred. Please verify references and constraints."
        );
        problem.setType(URI.create("about:blank"));
        problem.setTitle(HttpStatus.CONFLICT.getReasonPhrase());
        if (request != null) {
            problem.setInstance(URI.create(request.getRequestURI()));
        }
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(InactiveResourceException.class)
    public ResponseEntity<ProblemDetail> handleInactiveResource(
            InactiveResourceException exception,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setType(URI.create("about:blank"));
        problem.setTitle(HttpStatus.CONFLICT.getReasonPhrase());
        if (request != null) {
            problem.setInstance(URI.create(request.getRequestURI()));
        }
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler({RoleChangeConflictException.class, OptimisticLockingFailureException.class})
    public ResponseEntity<ProblemDetail> handleRoleChangeConflict(
            RuntimeException exception,
            HttpServletRequest request
    ) {
        String detail = exception instanceof RoleChangeConflictException
                ? exception.getMessage()
                : "The user was modified by another request. Refresh and try again.";
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, detail);
        problem.setType(URI.create("about:blank"));
        problem.setTitle(HttpStatus.CONFLICT.getReasonPhrase());
        problem.setInstance(URI.create(request.getRequestURI()));
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAccessDenied(
            AccessDeniedException exception,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.FORBIDDEN,
                "Access is denied."
        );
        problem.setType(URI.create("about:blank"));
        problem.setTitle(HttpStatus.FORBIDDEN.getReasonPhrase());
        if (request != null) {
            problem.setInstance(URI.create(request.getRequestURI()));
        }
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(problem);
    }

    @ExceptionHandler(MlServiceUnavailableException.class)
    public ResponseEntity<ProblemDetail> handleMlServiceUnavailable(
            MlServiceUnavailableException exception,
            HttpServletRequest request
    ) {
        log.atError()
                .addKeyValue("event", "recommendation.unavailable")
                .addKeyValue("httpStatus", HttpStatus.SERVICE_UNAVAILABLE.value())
                .addKeyValue("requestPath", request.getRequestURI())
                .addKeyValue("exceptionType", exception.getClass().getSimpleName())
                .log("Recommendation service unavailable; no substitute recommendations were produced");
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE,
                "The recommendation engine is currently unavailable. Please retry later."
        );
        problem.setType(URI.create("about:blank"));
        problem.setTitle(HttpStatus.SERVICE_UNAVAILABLE.getReasonPhrase());
        problem.setInstance(URI.create(request.getRequestURI()));
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(problem);
    }

    @ExceptionHandler(MlRequestRejectedException.class)
    public ResponseEntity<ProblemDetail> handleMlRequestRejected(
            MlRequestRejectedException exception,
            HttpServletRequest request
    ) {
        log.atError()
                .addKeyValue("event", "recommendation.payload_rejected")
                .addKeyValue("httpStatus", HttpStatus.BAD_GATEWAY.value())
                .addKeyValue("mlStatus", exception.statusCode())
                .addKeyValue("requestPath", request.getRequestURI())
                .log("Recommendation payload rejected by the ML service");
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_GATEWAY,
                "The recommendation engine rejected the submitted profile."
        );
        problem.setType(URI.create("about:blank"));
        problem.setTitle(HttpStatus.BAD_GATEWAY.getReasonPhrase());
        problem.setInstance(URI.create(request.getRequestURI()));
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(problem);
    }

    @ExceptionHandler(SkillAssessmentIncompleteException.class)
    public ResponseEntity<ProblemDetail> handleSkillAssessmentIncomplete(
            SkillAssessmentIncompleteException exception,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setType(URI.create("about:blank"));
        problem.setTitle(HttpStatus.CONFLICT.getReasonPhrase());
        problem.setInstance(URI.create(request.getRequestURI()));
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(NoSkillDeficitException.class)
    public ResponseEntity<ProblemDetail> handleNoSkillDeficit(
            NoSkillDeficitException exception,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setType(URI.create("about:blank"));
        problem.setTitle(HttpStatus.CONFLICT.getReasonPhrase());
        problem.setInstance(URI.create(request.getRequestURI()));
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(LearnerProfileIncompleteException.class)
    public ResponseEntity<ProblemDetail> handleLearnerProfileIncomplete(
            LearnerProfileIncompleteException exception,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setType(URI.create("about:blank"));
        problem.setTitle(HttpStatus.CONFLICT.getReasonPhrase());
        problem.setInstance(URI.create(request.getRequestURI()));
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(CurriculumNotGeneratedException.class)
    public ResponseEntity<ProblemDetail> handleCurriculumNotGenerated(
            CurriculumNotGeneratedException exception,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problem.setType(URI.create("about:blank"));
        problem.setTitle("Learning curriculum not generated");
        if (request != null) {
            problem.setInstance(URI.create(request.getRequestURI()));
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }

    @ExceptionHandler(MilestoneUnavailableException.class)
    public ResponseEntity<ProblemDetail> handleMilestoneUnavailable(
            MilestoneUnavailableException exception,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setType(URI.create("about:blank"));
        problem.setTitle("Curriculum milestone unavailable");
        if (request != null) {
            problem.setInstance(URI.create(request.getRequestURI()));
        }
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(CurriculumUnavailableException.class)
    public ResponseEntity<ProblemDetail> handleCurriculumUnavailable(
            CurriculumUnavailableException exception,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setType(URI.create("about:blank"));
        problem.setTitle("Learning curriculum unavailable");
        if (request != null) {
            problem.setInstance(URI.create(request.getRequestURI()));
        }
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ProblemDetail> handleResponseStatus(
            ResponseStatusException exception,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(exception.getStatusCode(), exception.getReason());
        problem.setType(URI.create("about:blank"));
        if (exception.getStatusCode() instanceof HttpStatus httpStatus) {
            problem.setTitle(httpStatus.getReasonPhrase());
        } else {
            problem.setTitle(exception.getStatusCode().toString());
        }
        if (request != null) {
            problem.setInstance(URI.create(request.getRequestURI()));
        }
        return ResponseEntity.status(exception.getStatusCode()).body(problem);
    }
}
