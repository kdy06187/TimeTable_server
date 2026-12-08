package com.timetable.server.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.Environment;

/**
 * DB 계정 환경 변수가 빠졌으면 DB 연결을 만들기 전에 기동을 멈춘다.
 * 이 검사가 없으면 "${DB_PASSWORD}" 글자 그대로 접속을 시도해서 원인이 안 보이는 오류가 난다.
 */
public class RequiredDbSecretsCheck implements EnvironmentPostProcessor {

    private static final Map<String, String> REQUIRED = Map.of(
            "spring.datasource.username", "DB_USERNAME",
            "spring.datasource.password", "DB_PASSWORD");

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        List<String> missing = findMissingEnvVars(environment);
        if (!missing.isEmpty()) {
            // 값은 절대 넣지 않고 빠진 변수 이름만 알린다.
            throw new IllegalStateException(
                    "필수 환경 변수가 없습니다: " + String.join(", ", missing)
                            + " (README의 실행 방법 참고)");
        }
    }

    static List<String> findMissingEnvVars(Environment environment) {
        List<String> missing = new ArrayList<>();
        for (Map.Entry<String, String> entry : REQUIRED.entrySet()) {
            if (!isResolvable(environment, entry.getKey())) {
                missing.add(entry.getValue());
            }
        }
        missing.sort(null);
        return missing;
    }

    private static boolean isResolvable(Environment environment, String key) {
        try {
            environment.getProperty(key);
            return true;
        } catch (IllegalArgumentException unresolvedPlaceholder) {
            // getProperty는 풀 수 없는 ${...}를 만나면 이 예외를 던진다.
            return false;
        }
    }
}
