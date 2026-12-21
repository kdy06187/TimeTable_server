package com.timetable.server.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.filter.OncePerRequestFilter;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(ErrorResponseSettingsTest.TestErrorTriggerConfig.class)
class ErrorResponseSettingsTest {

    private static final String FILTER_ERROR_PATH = "/test/error-settings/filter-failure";
    private static final String CONTROLLER_ERROR_PATH = "/test/error-settings/controller-failure";
    private static final String FILTER_SECRET_MESSAGE = "internal-filter-exception-detail-do-not-expose";
    private static final String CONTROLLER_SECRET_MESSAGE = "internal-controller-exception-detail-do-not-expose";
    private static final String BROWSER_ACCEPT_HTML =
            "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8";

    private static final HttpClient HTTP_CLIENT =
            HttpClient.newBuilder()
                    .version(HttpClient.Version.HTTP_1_1)
                    .connectTimeout(Duration.ofSeconds(5))
                    .build();

    @Value("${local.server.port}")
    private int port;

    @Value("${server.address:127.0.0.1}")
    private String serverAddress;

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private Environment environment;

    @Test
    void errorSettingsAreBoundToErrorPropertiesAndWhitelabelViewBeanIsAbsent() {
        assertThat(environment.getProperty("spring.web.error.include-stacktrace")).isEqualTo("never");
        assertThat(environment.getProperty("spring.web.error.include-message")).isEqualTo("never");
        assertThat(environment.getProperty("spring.web.error.whitelabel.enabled", Boolean.class)).isFalse();
        assertThat(applicationContext.containsBean("error")).isFalse();

        Object boundErrorProperties = findBoundErrorProperties();
        assertThat(boundErrorProperties).isNotNull();

        BeanWrapperImpl errorProps = new BeanWrapperImpl(boundErrorProperties);
        assertThat(String.valueOf(errorProps.getPropertyValue("includeStacktrace")))
                .isEqualToIgnoringCase("NEVER");
        assertThat(String.valueOf(errorProps.getPropertyValue("includeMessage")))
                .isEqualToIgnoringCase("NEVER");
        assertThat(errorProps.getPropertyValue("whitelabel.enabled")).isEqualTo(Boolean.FALSE);
    }

    @Test
    void htmlRequestToErrorEndpointDoesNotContainWhitelabelErrorPage() throws Exception {
        HttpResponse<String> response = get("/error", MediaType.TEXT_HTML_VALUE);

        assertThat(response.statusCode()).isBetween(400, 599);
        assertThat(response.body()).doesNotContainIgnoringCase("Whitelabel Error Page");
    }

    @Test
    void htmlRequestToNonExistentPathDoesNotContainWhitelabelErrorPage() throws Exception {
        HttpResponse<String> htmlOnlyResponse =
                get("/non-existent-path-for-error-settings-test", MediaType.TEXT_HTML_VALUE);
        HttpResponse<String> browserResponse =
                get("/non-existent-path-for-error-settings-test", BROWSER_ACCEPT_HTML);

        assertThat(htmlOnlyResponse.statusCode()).isBetween(400, 599);
        assertThat(htmlOnlyResponse.body()).doesNotContainIgnoringCase("Whitelabel Error Page");

        assertThat(browserResponse.statusCode()).isEqualTo(HttpStatus.NOT_FOUND.value());
        assertThat(browserResponse.body()).doesNotContainIgnoringCase("Whitelabel Error Page");
    }

    @Test
    void jsonErrorResponseFromErrorEndpointOmitsTraceAndRawExceptionMessage() throws Exception {
        HttpResponse<String> response =
                get(FILTER_ERROR_PATH + "?trace=true&message=true", MediaType.APPLICATION_JSON_VALUE);

        assertThat(response.statusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
        assertThat(response.headers().firstValue(HttpHeaders.CONTENT_TYPE).orElse(""))
                .contains(MediaType.APPLICATION_JSON_VALUE);

        Map<String, Object> body = JsonPath.read(response.body(), "$");
        assertThat(body).doesNotContainKey("trace");
        assertThat(body).doesNotContainKey("message");
        assertThat(response.body())
                .doesNotContain(FILTER_SECRET_MESSAGE)
                .doesNotContain(IllegalStateException.class.getName())
                .doesNotContain("at com.timetable.server");
    }

    @Test
    void jsonErrorResponseFromUnhandledControllerExceptionOmitsTraceAndRawExceptionMessage()
            throws Exception {
        HttpResponse<String> response =
                get(CONTROLLER_ERROR_PATH + "?trace=true&message=true", MediaType.APPLICATION_JSON_VALUE);

        assertThat(response.statusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
        assertThat(response.headers().firstValue(HttpHeaders.CONTENT_TYPE).orElse(""))
                .contains(MediaType.APPLICATION_JSON_VALUE);

        Map<String, Object> body = JsonPath.read(response.body(), "$");
        assertThat(body)
                .containsEntry("code", "INTERNAL_ERROR")
                .containsEntry("message", "서버에 문제가 생겼습니다. 잠시 후 다시 시도해 주세요.")
                .doesNotContainKey("trace")
                .hasSize(2);
        assertThat(response.body())
                .doesNotContain(CONTROLLER_SECRET_MESSAGE)
                .doesNotContain(RuntimeException.class.getName())
                .doesNotContain("at com.timetable.server");
    }

    private HttpResponse<String> get(String pathAndQuery, String acceptHeader)
            throws IOException, InterruptedException {
        String host = "0.0.0.0".equals(serverAddress) ? "127.0.0.1" : serverAddress;
        HttpRequest request =
                HttpRequest.newBuilder(URI.create("http://" + host + ":" + port + pathAndQuery))
                        .timeout(Duration.ofSeconds(5))
                        .header(HttpHeaders.ACCEPT, acceptHeader)
                        .GET()
                        .build();
        return HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private Object findBoundErrorProperties() {
        Map<String, Object> configBeans =
                applicationContext.getBeansWithAnnotation(ConfigurationProperties.class);
        Object fromSpringWeb = null;
        Object fromServer = null;

        for (Map.Entry<String, Object> entry : configBeans.entrySet()) {
            ConfigurationProperties annotation =
                    applicationContext.findAnnotationOnBean(entry.getKey(), ConfigurationProperties.class);
            if (annotation == null) {
                continue;
            }
            String prefix = !annotation.prefix().isEmpty() ? annotation.prefix() : annotation.value();
            Object bean = entry.getValue();
            if ("spring.web.error".equals(prefix)) {
                return bean;
            }
            if ("spring.web".equals(prefix)) {
                BeanWrapperImpl wrapper = new BeanWrapperImpl(bean);
                if (wrapper.isReadableProperty("error")) {
                    fromSpringWeb = wrapper.getPropertyValue("error");
                }
            }
            if ("server".equals(prefix)) {
                BeanWrapperImpl wrapper = new BeanWrapperImpl(bean);
                if (wrapper.isReadableProperty("error")) {
                    fromServer = wrapper.getPropertyValue("error");
                }
            }
        }
        return fromSpringWeb != null ? fromSpringWeb : fromServer;
    }

    @TestConfiguration
    static class TestErrorTriggerConfig {

        // GlobalExceptionHandler를 거치지 않고 컨테이너 /error 경로까지 태워 기본 오류 설정을 검증한다.
        @Bean
        OncePerRequestFilter testErrorTriggerFilter() {
            return new OncePerRequestFilter() {
                @Override
                protected void doFilterInternal(
                        HttpServletRequest request,
                        HttpServletResponse response,
                        FilterChain filterChain)
                        throws ServletException, IOException {
                    if (FILTER_ERROR_PATH.equals(request.getRequestURI())) {
                        throw new IllegalStateException(FILTER_SECRET_MESSAGE);
                    }
                    filterChain.doFilter(request, response);
                }
            };
        }

        @Bean
        TestErrorTriggerController testErrorTriggerController() {
            return new TestErrorTriggerController();
        }
    }

    @RestController
    static class TestErrorTriggerController {

        @GetMapping(CONTROLLER_ERROR_PATH)
        String triggerUnexpectedError() {
            throw new RuntimeException(CONTROLLER_SECRET_MESSAGE);
        }
    }
}
