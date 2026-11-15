package io.skillgap.backend.assessment.service;

import io.skillgap.backend.assessment.domain.Question;
import io.skillgap.backend.assessment.mapper.QuestionMapper;
import io.skillgap.backend.assessment.repository.QuestionRepository;
import io.skillgap.backend.assessment.web.dto.AdminQuestionRequest;
import io.skillgap.backend.assessment.web.dto.AdminQuestionResponse;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.service.FrameworkService;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuestionService {

    private final QuestionRepository questions;
    private final FrameworkService framework;
    private final QuestionMapper mapper;

    public List<AdminQuestionResponse> list(Long skillId, Integer difficulty) {
        return mapper.toResponses(questions.findAdminQuestions(skillId, difficulty));
    }

    public AdminQuestionResponse get(Long id) {
        return mapper.toResponse(questions.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Assessment question not found")));
    }

    @Transactional
    public AdminQuestionResponse create(AdminQuestionRequest request) {
        List<String> options = distinctOptions(request);
        Skill skill = framework.requireActiveSkills(List.of(request.skillId())).iterator().next();
        Question question = new Question(skill, request.prompt().strip(), request.difficulty(), options,
            request.correctOptionIndexes(), request.explanation().strip());
        return mapper.toResponse(questions.save(question));
    }

    @Transactional
    public AdminQuestionResponse update(Long id, AdminQuestionRequest request) {
        Question question = questions.findForUpdate(id)
            .orElseThrow(() -> new EntityNotFoundException("Assessment question not found"));
        List<String> options = distinctOptions(request);
        Skill skill = framework.requireActiveSkills(List.of(request.skillId())).iterator().next();
        question.update(skill, request.prompt().strip(), request.difficulty(), options,
            request.correctOptionIndexes(), request.explanation().strip());
        return mapper.toResponse(question);
    }

    private List<String> distinctOptions(AdminQuestionRequest request) {
        List<String> options = request.options().stream().map(String::strip).toList();
        if (options.stream().distinct().count() != options.size()) {
            throw new IllegalArgumentException("Answer choices must be distinct");
        }
        if (request.correctOptionIndexes().stream().distinct().count() != request.correctOptionIndexes().size()) {
            throw new IllegalArgumentException("Correct answer indexes must be distinct");
        }
        return options;
    }
}
