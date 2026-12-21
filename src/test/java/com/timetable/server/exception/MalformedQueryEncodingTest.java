package com.timetable.server.exception;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;

// MockMvc는 Tomcat의 쿼리 디코딩을 거치지 않으므로 실제 서버에 인코딩된 주소를 그대로 보낸다.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class MalformedQueryEncodingTest {

    private static final String SUMMARY_PATH = "/api/grades/summary";

    private static final HttpClient HTTP_CLIENT =
            HttpClient.newBuilder()
                    .version(HttpClient.Version.HTTP_1_1)
                    .connectTimeout(Duration.ofSeconds(5))
                    .build();

    @Value("${local.server.port}")
    private int port;

    @Value("${server.address:127.0.0.1}")
    private String serverAddress;

    @Test
    void cp949EncodedSemesterQueryReturnsBadRequestWithoutInternalDetails() throws Exception {
        HttpResponse<String> response = get(SUMMARY_PATH + "?semester=1%C7%D0%B3%E2+1%C7%D0%B1%E2");

        assertThat(response.statusCode()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(response.headers().firstValue(HttpHeaders.CONTENT_TYPE).orElse(""))
                .contains(MediaType.APPLICATION_JSON_VALUE);

        Map<String, Object> body = JsonPath.read(response.body(), "$");
        assertThat(body)
                .containsEntry("code", "INVALID_REQUEST")
                .containsEntry("message", "요청 형식이 올바르지 않습니다.")
                .hasSize(2);
        assertThat(response.body())
                .doesNotContain("InvalidParameterException")
                .doesNotContain("Character decoding")
                .doesNotContain("org.apache");
    }

    @Test
    void invalidUtf8ByteSequenceInSemesterQueryReturnsBadRequestWithInvalidRequestCode()
            throws Exception {
        HttpResponse<String> response = get(SUMMARY_PATH + "?semester=%C3%28");

        assertThat(response.statusCode()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(response.headers().firstValue(HttpHeaders.CONTENT_TYPE).orElse(""))
                .contains(MediaType.APPLICATION_JSON_VALUE);

        Map<String, Object> body = JsonPath.read(response.body(), "$");
        assertThat(body)
                .containsEntry("code", "INVALID_REQUEST")
                .containsEntry("message", "요청 형식이 올바르지 않습니다.")
                .hasSize(2);
        assertThat(response.body())
                .doesNotContain("InvalidParameterException")
                .doesNotContain("Character decoding")
                .doesNotContain("org.apache");
    }

    @Test
    void validUtf8EncodedSemesterQueryReturnsOkWithDecodedSemester() throws Exception {
        HttpResponse<String> response =
                get(SUMMARY_PATH + "?semester=1%ED%95%99%EB%85%84%201%ED%95%99%EA%B8%B0");

        assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value());
        assertThat(response.headers().firstValue(HttpHeaders.CONTENT_TYPE).orElse(""))
                .contains(MediaType.APPLICATION_JSON_VALUE);

        Map<String, Object> body = JsonPath.read(response.body(), "$");
        assertThat(body).containsEntry("semester", "1학년 1학기");
    }

    private HttpResponse<String> get(String encodedPathAndQuery)
            throws IOException, InterruptedException {
        String host = "0.0.0.0".equals(serverAddress) ? "127.0.0.1" : serverAddress;
        HttpRequest request =
                HttpRequest.newBuilder(URI.create("http://" + host + ":" + port + encodedPathAndQuery))
                        .timeout(Duration.ofSeconds(5))
                        .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                        .GET()
                        .build();
        return HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }
}
