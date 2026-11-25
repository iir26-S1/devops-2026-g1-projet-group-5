package io.skillgap.backend.common.config;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "skillgap.assessment.scoring")
public record AssessmentScoringProperties(
        @DecimalMin("0.5") @DecimalMax("1.0") double masteryThreshold
) {
}
