package io.skillgap.backend.recommendation;

import static org.assertj.core.api.Assertions.assertThat;

import io.skillgap.backend.assessment.service.AssessmentSkillLevelProvider;
import io.skillgap.backend.recommendation.domain.SkillLevelProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class SkillLevelProviderWiringTest {

    @Autowired
    private SkillLevelProvider skillLevelProvider;

    @Autowired
    private ApplicationContext context;

    @Test
    void assessmentProviderIsTheSingleSkillLevelProvider() {
        assertThat(skillLevelProvider).isInstanceOf(AssessmentSkillLevelProvider.class);
        assertThat(context.getBeanNamesForType(SkillLevelProvider.class)).hasSize(1);
    }
}
