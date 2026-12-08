package com.timetable.server.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.timetable.server.TimeTableApplication;
import java.sql.SQLException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.boot.Banner;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.StandardEnvironment;

class StartupWithoutSecretTest {

    private StandardEnvironment createIsolatedEnvironment(Map<String, Object> envVars) {
        StandardEnvironment environment =
                new StandardEnvironment() {
                    @Override
                    protected void customizePropertySources(MutablePropertySources propertySources) {
                        // 호스트 PC의 시스템 환경 변수와 시스템 속성이 유입되지 않게 비워 둔다.
                    }
                };
        if (!envVars.isEmpty()) {
            environment.getPropertySources().addFirst(new MapPropertySource("isolatedTestEnv", envVars));
        }
        return environment;
    }

    private ConfigurableApplicationContext startApplication(StandardEnvironment environment) {
        return new SpringApplicationBuilder(TimeTableApplication.class)
                .web(WebApplicationType.NONE)
                .bannerMode(Banner.Mode.OFF)
                .registerShutdownHook(false)
                .environment(environment)
                .run();
    }

    private String collectCauseMessages(Throwable throwable) {
        StringBuilder messages = new StringBuilder();
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        Throwable current = throwable;
        while (current != null && visited.add(current)) {
            if (current.getMessage() != null) {
                messages.append(current.getMessage()).append('\n');
            }
            current = current.getCause();
        }
        return messages.toString();
    }

    private boolean hasCauseOfType(Throwable throwable, Class<? extends Throwable> targetType) {
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        Throwable current = throwable;
        while (current != null && visited.add(current)) {
            if (targetType.isInstance(current)) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    @Test
    void isolatedEnvironmentExcludesSystemEnvironmentAndSystemProperties() {
        StandardEnvironment environment = createIsolatedEnvironment(Map.of());

        assertThat(environment.getPropertySources().contains(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME))
                .isFalse();
        assertThat(environment.getPropertySources().contains(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME))
                .isFalse();
    }

    @Test
    void startupFailsWithDbPasswordInCauseChainWhenEnvironmentIsEmpty() {
        StandardEnvironment environment = createIsolatedEnvironment(Map.of());

        Throwable thrown =
                catchThrowable(
                        () -> {
                            try (ConfigurableApplicationContext ignored = startApplication(environment)) {
                                // 기동 실패를 기대한다.
                            }
                        });

        assertThat(thrown).isNotNull();
        assertThat(collectCauseMessages(thrown)).contains("DB_PASSWORD");
        assertThat(hasCauseOfType(thrown, SQLException.class)).isFalse();
    }

    @Test
    void startupFailsWithDbPasswordInCauseChainWhenOnlyUsernameIsProvided() {
        StandardEnvironment environment =
                createIsolatedEnvironment(Map.of("DB_USERNAME", "test_user"));

        Throwable thrown =
                catchThrowable(
                        () -> {
                            try (ConfigurableApplicationContext ignored = startApplication(environment)) {
                                // 기동 실패를 기대한다.
                            }
                        });

        assertThat(thrown).isNotNull();
        assertThat(collectCauseMessages(thrown)).contains("DB_PASSWORD");
        assertThat(hasCauseOfType(thrown, SQLException.class)).isFalse();
    }

    @Test
    void startupFailsWithDbUsernameInCauseChainWhenOnlyPasswordIsProvided() {
        StandardEnvironment environment =
                createIsolatedEnvironment(Map.of("DB_PASSWORD", "test_placeholder_value"));

        Throwable thrown =
                catchThrowable(
                        () -> {
                            try (ConfigurableApplicationContext ignored = startApplication(environment)) {
                                // 기동 실패를 기대한다.
                            }
                        });

        assertThat(thrown).isNotNull();
        assertThat(collectCauseMessages(thrown)).contains("DB_USERNAME");
        assertThat(hasCauseOfType(thrown, SQLException.class)).isFalse();
    }

    @Test
    void startupSucceedsWhenRequiredEnvVarsAreProvidedWithInMemoryDatabase() {
        StandardEnvironment environment =
                createIsolatedEnvironment(
                        Map.of(
                                "DB_USERNAME", "test_user",
                                "DB_PASSWORD", "test_placeholder_value",
                                "DB_URL", "jdbc:h2:mem:startup_secret_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
                                "spring.datasource.driver-class-name", "org.h2.Driver",
                                "spring.jpa.hibernate.ddl-auto", "create-drop",
                                "spring.h2.console.enabled", "false"));

        try (ConfigurableApplicationContext context = startApplication(environment)) {
            assertThat(context.isActive()).isTrue();
            assertThat(context.getEnvironment().getProperty("spring.datasource.username"))
                    .isEqualTo("test_user");
            assertThat(context.getEnvironment().getProperty("spring.datasource.password"))
                    .isEqualTo("test_placeholder_value");
        }
    }
}
