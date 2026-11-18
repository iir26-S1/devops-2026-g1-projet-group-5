package io.skillgap.backend.assessment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.skillgap.backend.assessment.domain.Question;
import io.skillgap.backend.assessment.mapper.QuestionMapper;
import io.skillgap.backend.assessment.repository.QuestionRepository;
import io.skillgap.backend.assessment.web.dto.AdminQuestionRequest;
import io.skillgap.backend.assessment.web.dto.AdminQuestionResponse;
import io.skillgap.backend.framework.domain.Skill;
import io.skillgap.backend.framework.service.FrameworkService;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QuestionServiceTest {

    @Mock
    private QuestionRepository questions;

    @Mock
    private FrameworkService framework;

    private QuestionService service;
    private Skill docker;

    @BeforeEach
    void setUp() {
        QuestionMapper mapper = Mappers.getMapper(QuestionMapper.class);
        service = new QuestionService(questions, framework, mapper);
        docker = new Skill("Docker", "Platform", "Containers");
    }

    @Test
    void list_returnsMappedQuestions() {
        Question question = new Question(docker, "Prompt text", 2,
            List.of("A", "B", "C", "D"), List.of(0, 2), "Explanation text");
        when(questions.findAdminQuestions(1L, 2)).thenReturn(List.of(question));

        List<AdminQuestionResponse> responses = service.list(1L, 2);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).prompt()).isEqualTo("Prompt text");
        assertThat(responses.get(0).difficulty()).isEqualTo(2);
        assertThat(responses.get(0).correctOptionIndexes()).containsExactly(0, 2);
    }

    @Test
    void get_returnsQuestionWhenFound() {
        Question question = new Question(docker, "Prompt text", 3,
            List.of("A", "B", "C", "D"), List.of(1), "Explanation text");
        when(questions.findDetailById(42L)).thenReturn(Optional.of(question));

        AdminQuestionResponse response = service.get(42L);

        assertThat(response.prompt()).isEqualTo("Prompt text");
        assertThat(response.difficulty()).isEqualTo(3);
        assertThat(response.correctOptionIndexes()).containsExactly(1);
    }

    @Test
    void get_throwsWhenNotFound() {
        when(questions.findDetailById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L))
            .isInstanceOf(EntityNotFoundException.class)
            .hasMessage("Assessment question not found");
    }

    @Test
    void save_createsNewQuestion() {
        AdminQuestionRequest request = new AdminQuestionRequest(
            1L, " Which command? ", 2,
            List.of(" docker ps ", " docker run ", " docker build ", " docker images "),
            List.of(0, 2), " Works with containers. "
        );
        when(framework.requireActiveSkills(List.of(1L))).thenReturn(Set.of(docker));
        when(questions.save(any(Question.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AdminQuestionResponse response = service.save(null, request);

        assertThat(response.prompt()).isEqualTo("Which command?");
        assertThat(response.explanation()).isEqualTo("Works with containers.");
        assertThat(response.options()).containsExactly("docker ps", "docker run", "docker build", "docker images");
        assertThat(response.correctOptionIndexes()).containsExactly(0, 2);
        verify(questions).save(any(Question.class));
    }

    @Test
    void save_updatesExistingQuestion() {
        Question question = new Question(docker, "Old prompt", 1,
            List.of("A", "B", "C", "D"), List.of(0), "Old explanation");
        when(questions.findForUpdate(10L)).thenReturn(Optional.of(question));
        when(framework.requireActiveSkills(List.of(1L))).thenReturn(Set.of(docker));

        AdminQuestionRequest request = new AdminQuestionRequest(
            1L, "Updated prompt", 4,
            List.of("W", "X", "Y", "Z"), List.of(1, 3), "Updated explanation"
        );

        AdminQuestionResponse response = service.save(10L, request);

        assertThat(response.prompt()).isEqualTo("Updated prompt");
        assertThat(response.difficulty()).isEqualTo(4);
        assertThat(response.options()).containsExactly("W", "X", "Y", "Z");
        assertThat(response.correctOptionIndexes()).containsExactly(1, 3);
    }

    @Test
    void save_rejectsDuplicateOptions() {
        AdminQuestionRequest request = new AdminQuestionRequest(
            1L, "Prompt", 2,
            List.of("docker ps", " docker ps ", "docker run", "docker build"),
            List.of(0), "Explanation"
        );

        assertThatThrownBy(() -> service.save(null, request))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Answer choices must be distinct");
    }

    @Test
    void save_rejectsDuplicateCorrectOptionIndexes() {
        AdminQuestionRequest request = new AdminQuestionRequest(
            1L, "Prompt", 2,
            List.of("A", "B", "C", "D"),
            List.of(1, 1), "Explanation"
        );

        assertThatThrownBy(() -> service.save(null, request))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Correct answer indexes must be distinct");
    }

    @Test
    void save_rejectsArchivedSkill() {
        AdminQuestionRequest request = new AdminQuestionRequest(
            1L, "Prompt", 2,
            List.of("A", "B", "C", "D"),
            List.of(0), "Explanation"
        );
        when(framework.requireActiveSkills(List.of(1L)))
            .thenThrow(new IllegalArgumentException("Cannot link an archived skill"));

        assertThatThrownBy(() -> service.save(null, request))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Cannot link an archived skill");
    }
}
