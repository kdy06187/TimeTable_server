package com.timetable.server.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ClassPathResource;

class ConfigSecretTest {

    // 기본값(:...) 없는 순수 환경 변수 자리 표시자만 허용한다.
    private static final Pattern ENV_PLACEHOLDER_PATTERN =
            Pattern.compile("^\\$\\{[A-Za-z_][A-Za-z0-9_]*\\}$");

    static boolean isEnvPlaceholder(String value) {
        return value != null && ENV_PLACEHOLDER_PATTERN.matcher(value).matches();
    }

    private Properties loadMainApplicationProperties() throws IOException {
        ClassPathResource resource = new ClassPathResource("application.properties");
        assertThat(resource.exists()).isTrue();

        Properties properties = new Properties();
        try (InputStreamReader reader =
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties;
    }

    @Test
    void datasourcePasswordInApplicationPropertiesUsesEnvPlaceholder() throws IOException {
        Properties properties = loadMainApplicationProperties();
        String password = properties.getProperty("spring.datasource.password");

        assertThat(isEnvPlaceholder(password)).isTrue();
    }

    @Test
    void datasourceUsernameInApplicationPropertiesUsesEnvPlaceholder() throws IOException {
        Properties properties = loadMainApplicationProperties();
        String username = properties.getProperty("spring.datasource.username");

        assertThat(isEnvPlaceholder(username)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"${DB_PASSWORD}", "${DB_USERNAME}", "${A}", "${_DB_PASS_1}"})
    void envPlaceholderPatternAcceptsValidEnvPlaceholders(String value) {
        assertThat(isEnvPlaceholder(value)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "plainValue", "sample-text-123"})
    void envPlaceholderPatternRejectsPlainTextAndBlankValues(String value) {
        assertThat(isEnvPlaceholder(value)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "${}",
                "${DB_PASSWORD:fallback}",
                "${DB_PASSWORD:}",
                "${1DB_PASSWORD}",
                "${DB_PASSWORD",
                "$DB_PASSWORD",
                "prefix${DB_PASSWORD}",
                "${DB_PASSWORD}suffix",
                "${ DB_PASSWORD }"
            })
    void envPlaceholderPatternRejectsMalformedOrDefaultedPlaceholders(String value) {
        assertThat(isEnvPlaceholder(value)).isFalse();
    }
}
