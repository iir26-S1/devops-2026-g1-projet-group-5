package io.skillgap.backend.assessment.service;

import io.skillgap.backend.account.service.UserProfileService;
import io.skillgap.backend.assessment.domain.AssessmentDiagnosticReport;
import io.skillgap.backend.assessment.domain.AssessmentSession;
import io.skillgap.backend.assessment.domain.AssessmentSessionQuestion;
import io.skillgap.backend.assessment.domain.AssessmentSessionStatus;
import io.skillgap.backend.assessment.domain.Question;
import io.skillgap.backend.assessment.mapper.AssessmentSessionMapper;
import io.skillgap.backend.assessment.repository.AssessmentSessionRepository;
import io.skillgap.backend.assessment.repository.QuestionRepository;
import io.skillgap.backend.assessment.web.dto.ActiveAssessmentSessionResponse;
import io.skillgap.backend.assessment.web.dto.AnswerSavedResponse;
import io.skillgap.backend.assessment.web.dto.AssessmentAnswerSubmissionRequest;
import io.skillgap.backend.assessment.web.dto.AssessmentSessionResponse;
import io.skillgap.backend.assessment.web.dto.StartAssessmentRequest;
import io.skillgap.backend.assessment.web.dto.SubmitAssessmentRequest;
import io.skillgap.backend.framework.domain.Job;
import io.skillgap.backend.framework.domain.JobSkillRequirement;
import io.skillgap.backend.framework.service.FrameworkService;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AssessmentSessionService {

    private static final int MAX_QUESTION_BUDGET = 24;

    private final AssessmentSessionRepository sessions;
    private final QuestionRepository questions;
    private final AssessmentSessionMapper mapper;
    private final FrameworkService framework;
    private final UserProfileService userProfiles;
    private final AssessmentScoringService scoring;

    @Transactional
    public AssessmentSessionResponse start(Long learnerId, StartAssessmentRequest request) {
        Long selectedJobId = userProfiles.requireSelectedTargetJobIdForAssessmentStart(learnerId.toString());
        if (sessions.findFirstByLearnerIdAndStatusOrderByLastUpdatedAtDesc(
                learnerId,
                AssessmentSessionStatus.IN_PROGRESS
        ).isPresent()) {
            throw new AssessmentUnavailableException(
                    "Resume your in-progress assessment before starting another one"
            );
        }
        if (!selectedJobId.equals(request.jobId())) {
            throw new AccessDeniedException("Assessment must use the learner's selected target profession");
        }

        Job job = framework.requireActiveJobWithSkills(selectedJobId);
        List<JobSkillRequirement> competencies = job.getSkills().stream()
                .filter(requirement -> requirement.getSkill().isActive())
                .sorted(Comparator.comparing(requirement -> requirement.getSkill().getId()))
                .toList();
        if (competencies.isEmpty() || competencies.size() > MAX_QUESTION_BUDGET) {
            throw new AssessmentUnavailableException(
                    "The selected target profession must have between 1 and 24 active competencies"
            );
        }

        List<Long> skillIds = competencies.stream()
                .map(requirement -> requirement.getSkill().getId())
                .toList();
        List<Question> availableQuestions = questions.findForAssessment(skillIds);
        Map<Long, List<Question>> questionsBySkill = availableQuestions.stream()
                .collect(Collectors.groupingBy(
                        question -> question.getSkill().getId(),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));
        if (competencies.stream().anyMatch(requirement ->
                questionsBySkill.getOrDefault(requirement.getSkill().getId(), List.of()).isEmpty())) {
            throw new AssessmentUnavailableException(
                    "The question bank must contain an active question for every target competency"
            );
        }

        int questionBudget = Math.min(competencies.size() * 2, MAX_QUESTION_BUDGET);
        if (availableQuestions.size() < questionBudget) {
            throw new AssessmentUnavailableException(
                    "The question bank does not contain enough questions to fill this assessment"
            );
        }

        Instant startedAt = Instant.now();
        AssessmentSession session = AssessmentSession.create(
                learnerId,
                job.getId(),
                job.getTitle(),
                startedAt,
                questionBudget
        );
        chooseQuestions(competencies, questionsBySkill, questionBudget).forEach(selection ->
                session.addQuestion(new AssessmentSessionQuestion(
                        session,
                        selection.question(),
                        selection.targetLevel()
                ))
        );

        return toResponse(sessions.saveAndFlush(session));
    }

    public AssessmentSessionResponse getSession(Long assessmentId, Long learnerId) {
        return toResponse(sessions.findByIdAndLearnerId(assessmentId, learnerId)
                .orElseThrow(() -> new EntityNotFoundException("Assessment session not found")));
    }

    public Optional<ActiveAssessmentSessionResponse> getActiveSession(Long learnerId) {
        return sessions.findFirstByLearnerIdAndStatusOrderByLastUpdatedAtDesc(
                        learnerId,
                        AssessmentSessionStatus.IN_PROGRESS
                )
                .map(mapper::toActiveResponse);
    }

    @Transactional
    public AnswerSavedResponse saveAnswer(
            Long assessmentId,
            Long learnerId,
            AssessmentAnswerSubmissionRequest request
    ) {
        AssessmentSession session = requireOwnedSessionForUpdate(assessmentId, learnerId);
        Instant savedAt = Instant.now();
        session.saveAnswer(request.questionId(), request.selectedOptionIds(), savedAt);
        return new AnswerSavedResponse(request.questionId(), request.selectedOptionIds(), savedAt);
    }

    @Transactional
    public AssessmentDiagnosticReport submit(
            Long assessmentId,
            Long learnerId,
            SubmitAssessmentRequest request
    ) {
        AssessmentSession session = requireOwnedSessionForUpdate(assessmentId, learnerId);
        Map<Long, AssessmentAnswerSubmissionRequest> answers = indexAnswers(request.answers());
        Set<Long> sessionQuestionIds = session.getQuestions().stream()
                .map(AssessmentSessionQuestion::getQuestionId)
                .collect(Collectors.toSet());
        if (!answers.keySet().equals(sessionQuestionIds)) {
            throw new IllegalArgumentException("Submission must include an answer for every assessment question");
        }

        Instant completedAt = Instant.now();
        answers.values().forEach(answer -> {
            if (answer.selectedOptionIds().isEmpty()) {
                throw new IllegalArgumentException("Every assessment question must have a selected option");
            }
            session.saveAnswer(answer.questionId(), answer.selectedOptionIds(), completedAt);
        });

        List<CompetencyEvidence> evidence = session.getQuestions().stream()
                .collect(Collectors.groupingBy(
                        AssessmentSessionQuestion::getSkillId,
                        LinkedHashMap::new,
                        Collectors.toList()
                ))
                .values()
                .stream()
                .map(this::toCompetencyEvidence)
                .toList();

        AssessmentDiagnosticReport report = scoring.evaluate(new AssessmentEvaluationCommand(
                session.getId(),
                learnerId,
                session.getTargetJobId(),
                session.getTargetJobTitle(),
                completedAt,
                evidence
        ));
        session.complete(completedAt);
        return report;
    }

    private AssessmentSession requireOwnedSessionForUpdate(Long assessmentId, Long learnerId) {
        return sessions.findForUpdate(assessmentId, learnerId)
                .orElseThrow(() -> new EntityNotFoundException("Assessment session not found"));
    }

    private List<QuestionSelection> chooseQuestions(
            List<JobSkillRequirement> competencies,
            Map<Long, List<Question>> questionsBySkill,
            int questionBudget
    ) {
        List<QuestionSelection> selected = new ArrayList<>(questionBudget);
        for (int questionIndex = 0; selected.size() < questionBudget; questionIndex++) {
            int before = selected.size();
            for (JobSkillRequirement competency : competencies) {
                List<Question> skillQuestions = questionsBySkill.getOrDefault(
                        competency.getSkill().getId(),
                        List.of()
                );
                if (questionIndex < skillQuestions.size() && selected.size() < questionBudget) {
                    selected.add(new QuestionSelection(
                            skillQuestions.get(questionIndex),
                            competency.getTargetLevel()
                    ));
                }
            }
            if (selected.size() == before) {
                throw new AssessmentUnavailableException(
                        "The question bank does not contain enough questions to fill this assessment"
                );
            }
        }
        selected.sort(Comparator
                .comparingLong((QuestionSelection selection) -> selection.question().getSkill().getId())
                .thenComparingLong(selection -> selection.question().getId()));
        return List.copyOf(selected);
    }

    private Map<Long, AssessmentAnswerSubmissionRequest> indexAnswers(
            List<AssessmentAnswerSubmissionRequest> submissions
    ) {
        Map<Long, AssessmentAnswerSubmissionRequest> answers = new LinkedHashMap<>();
        for (AssessmentAnswerSubmissionRequest answer : submissions) {
            if (answers.putIfAbsent(answer.questionId(), answer) != null) {
                throw new IllegalArgumentException("Submission contains duplicate question answers");
            }
        }
        return answers;
    }

    private CompetencyEvidence toCompetencyEvidence(List<AssessmentSessionQuestion> questionsForSkill) {
        AssessmentSessionQuestion first = questionsForSkill.get(0);
        if (questionsForSkill.stream().anyMatch(question -> question.getTargetLevel() != first.getTargetLevel())) {
            throw new IllegalStateException("Assessment question snapshots have inconsistent target levels");
        }
        return new CompetencyEvidence(
                first.getSkillId(),
                first.getSkillName(),
                first.getTargetLevel(),
                questionsForSkill.stream()
                        .map(question -> new QuestionEvidence(
                                question.getDifficulty(),
                                question.isCorrect(),
                                question.getExplanation()
                        ))
                        .toList()
        );
    }

    private AssessmentSessionResponse toResponse(AssessmentSession session) {
        return mapper.toResponse(session);
    }

    private record QuestionSelection(Question question, int targetLevel) {
    }
}
