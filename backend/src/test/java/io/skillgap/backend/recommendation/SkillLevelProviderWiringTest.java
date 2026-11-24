package io.skillgap.backend.recommendation;

import static org.assertj.core.api.Assertions.assertThat;

import io.skillgap.backend.recommendation.domain.AssessedSkillLevel;
import io.skillgap.backend.recommendation.domain.SkillLevelProvider;
import io.skillgap.backend.recommendation.domain.UnavailableSkillLevelProvider;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.ActiveProfiles;

class SkillLevelProviderWiringTest {

    @Nested
    @SpringBootTest
    @ActiveProfiles("test")
    class WithoutARealProvider {

        @Autowired
        private SkillLevelProvider skillLevelProvider;

        @Autowired
        private ApplicationContext context;

        @Test
        void fallbackProviderIsRegisteredWhenNothingElseExists() {
            assertThat(skillLevelProvider).isInstanceOf(UnavailableSkillLevelProvider.class);
            assertThat(context.getBeanNamesForType(SkillLevelProvider.class)).hasSize(1);
        }

        @Test
        void fallbackNeverInventsLevels() {
            assertThat(skillLevelProvider.assessedLevels(1L)).isEmpty();
            assertThat(skillLevelProvider.acquiredSkillIds(1L)).isEmpty();
        }
    }

    @Nested
    @SpringBootTest
    @ActiveProfiles("test")
    class WithARealProvider {

        @TestConfiguration
        static class AssessmentBackedProviderConfig {

            @Bean
            SkillLevelProvider assessmentBackedSkillLevelProvider() {
                return new RecordingProvider();
            }
        }

        @Autowired
        private SkillLevelProvider skillLevelProvider;

        @Autowired
        private ApplicationContext context;

        @Test
        void realProviderReplacesTheFallbackWithoutEditingTheConfig() {
            assertThat(skillLevelProvider).isInstanceOf(RecordingProvider.class);
            assertThat(skillLevelProvider).isNotInstanceOf(UnavailableSkillLevelProvider.class);
        }

        @Test
        void exactlyOneProviderBeanRemains() {
            assertThat(context.getBeanNamesForType(SkillLevelProvider.class)).hasSize(1);
        }
    }

    static class RecordingProvider implements SkillLevelProvider {

        @Override
        public List<AssessedSkillLevel> assessedLevels(long learnerId) {
            return List.of(new AssessedSkillLevel(1L, 2, 4));
        }

        @Override
        public List<Long> acquiredSkillIds(long learnerId) {
            return List.of(4L);
        }
    }
}
