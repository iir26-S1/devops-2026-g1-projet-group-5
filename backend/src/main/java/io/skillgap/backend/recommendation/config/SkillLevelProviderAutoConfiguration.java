package io.skillgap.backend.recommendation.config;

import io.skillgap.backend.recommendation.domain.SkillLevelProvider;
import io.skillgap.backend.recommendation.domain.UnavailableSkillLevelProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * Registers the fallback skill level provider only while no real provider exists.
 *
 * <p>This is an auto-configuration on purpose: {@link ConditionalOnMissingBean} is only evaluated
 * reliably against user beans in auto-configuration classes, not in a regular {@code @Configuration}.
 * US-07 contributes its assessment-backed {@link SkillLevelProvider} as an ordinary bean, which then
 * wins without any edit here.
 */
@AutoConfiguration
public class SkillLevelProviderAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(SkillLevelProvider.class)
    public SkillLevelProvider unavailableSkillLevelProvider() {
        return new UnavailableSkillLevelProvider();
    }
}
