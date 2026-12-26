package com.lukxo.campusdate.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.io.ClassPathResource;

import static org.assertj.core.api.Assertions.assertThat;

class EnvironmentConfigurationTest {

    private static final String APPLICATION_LOG_LEVEL = "logging.level.com.lukxo.campusdate";

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer());

    @Test
    void applicationHasUnifiedContextPath() {
        contextRunner.withPropertyValues("spring.profiles.active=local").run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getEnvironment().getProperty("server.servlet.context-path")).isEqualTo("/api");
        });
    }

    @Test
    void onlyLocalAndDevYamlFilesAreProvided() {
        assertThat(new ClassPathResource("application.yml").exists()).isFalse();
        assertThat(new ClassPathResource("application-local.yml").exists()).isTrue();
        assertThat(new ClassPathResource("application-dev.yml").exists()).isTrue();
    }

    @Test
    void explicitLocalEnvironmentLoadsLocalConfiguration() {
        contextRunner.withPropertyValues("spring.profiles.active=local").run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getEnvironment().getActiveProfiles()).containsExactly("local");
            assertThat(context.getEnvironment().getProperty(APPLICATION_LOG_LEVEL)).isEqualTo("DEBUG");
        });
    }

    @Test
    void explicitDevEnvironmentLoadsDevConfiguration() {
        contextRunner.withPropertyValues("spring.profiles.active=dev").run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getEnvironment().getActiveProfiles()).containsExactly("dev");
            assertThat(context.getEnvironment().getProperty(APPLICATION_LOG_LEVEL)).isEqualTo("INFO");
        });
    }
}
