package io.skillgap.backend.assessment.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record AdminQuestionRequest(
    @NotNull @Positive Long skillId,
    @NotBlank @Size(max = 4000) String prompt,
    @NotNull @Min(1) @Max(5) Integer difficulty,
    @NotNull @Size(min = 4, max = 4) List<@NotBlank @Size(max = 1000) String> options,
    @NotNull @Size(min = 1, max = 4) List<@NotNull @Min(0) @Max(3) Integer> correctOptionIndexes,
    @NotBlank @Size(max = 4000) String explanation
) {
}
