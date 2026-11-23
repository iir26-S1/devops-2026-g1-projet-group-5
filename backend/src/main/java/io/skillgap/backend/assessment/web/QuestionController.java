package io.skillgap.backend.assessment.web;

import io.skillgap.backend.assessment.service.QuestionService;
import io.skillgap.backend.assessment.web.dto.AdminQuestionRequest;
import io.skillgap.backend.assessment.web.dto.AdminQuestionResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questions;

    @GetMapping
    public List<AdminQuestionResponse> list(
        @RequestParam(required = false) @Positive Long skillId,
        @RequestParam(required = false) @Min(1) @Max(5) Integer difficulty
    ) {
        return questions.list(skillId, difficulty);
    }

    @GetMapping("/{id}")
    public AdminQuestionResponse get(@PathVariable @Positive Long id) {
        return questions.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminQuestionResponse create(@Valid @RequestBody AdminQuestionRequest request) {
        return questions.save(null, request);
    }

    @PutMapping("/{id}")
    public AdminQuestionResponse update(@PathVariable @Positive Long id, @Valid @RequestBody AdminQuestionRequest request) {
        return questions.save(id, request);
    }
}
