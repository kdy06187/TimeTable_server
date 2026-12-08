package com.timetable.server.controller;

import com.timetable.server.dto.CourseCreateRequestDto;
import com.timetable.server.dto.CourseResponseDto;
import com.timetable.server.dto.CourseUpdateRequestDto;
import com.timetable.server.entity.Course;
import com.timetable.server.entity.CourseTime;
import com.timetable.server.service.CourseService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CourseController.class)
@ActiveProfiles("test")
class CourseCreditValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CourseService courseService;

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidCreateCreditCases")
    void createCourse_whenCreditIsMissingOrOutOfRange_returns400ValidationFailed(
            String caseName,
            String requestBody,
            String expectedMessage
    ) throws Exception {
        expectError(
                mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)),
                HttpStatus.BAD_REQUEST,
                "VALIDATION_FAILED",
                expectedMessage
        );
        verifyNoInteractions(courseService);
    }

    static Stream<Arguments> invalidCreateCreditCases() {
        return Stream.of(
                Arguments.of(
                        "과목 생성 시 학점이 누락되면 400",
                        """
                        { "semester": "1학년 1학기", "title": "자료구조", "isOnline": false }
                        """,
                        "학점을 입력해 주세요."
                ),
                Arguments.of(
                        "과목 생성 시 학점이 null이면 400",
                        """
                        { "semester": "1학년 1학기", "title": "자료구조", "isOnline": false, "credit": null }
                        """,
                        "학점을 입력해 주세요."
                ),
                Arguments.of(
                        "과목 생성 시 학점이 0이면 400",
                        """
                        { "semester": "1학년 1학기", "title": "자료구조", "isOnline": false, "credit": 0 }
                        """,
                        "학점은 1~4 사이로 입력해 주세요."
                ),
                Arguments.of(
                        "과목 생성 시 학점이 5이면 400",
                        """
                        { "semester": "1학년 1학기", "title": "자료구조", "isOnline": false, "credit": 5 }
                        """,
                        "학점은 1~4 사이로 입력해 주세요."
                ),
                Arguments.of(
                        "과목 생성 시 학점이 음수(-1)이면 400",
                        """
                        { "semester": "1학년 1학기", "title": "자료구조", "isOnline": false, "credit": -1 }
                        """,
                        "학점은 1~4 사이로 입력해 주세요."
                )
        );
    }

    @ParameterizedTest(name = "과목 생성 시 학점 경계값({0})이면 201")
    @ValueSource(ints = {1, 4})
    void createCourse_whenCreditIsAtValidBoundary_returns201(int credit) throws Exception {
        CourseResponseDto response = sampleCourseResponse(1L, credit);
        given(courseService.createCourse(any(CourseCreateRequestDto.class)))
                .willReturn(response);

        String requestBody = """
                {
                  "semester": "1학년 1학기",
                  "title": "자료구조",
                  "isOnline": false,
                  "credit": %d
                }
                """.formatted(credit);

        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.credit").value(credit));
    }

    @Test
    void createCourse_whenCreditIsDecimal_returns400InvalidRequestWithoutTruncating() throws Exception {
        String decimalCreditJson = """
                {
                  "semester": "1학년 1학기",
                  "title": "자료구조",
                  "isOnline": false,
                  "credit": 3.5
                }
                """;

        expectError(
                mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(decimalCreditJson)),
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "요청 형식이 올바르지 않습니다."
        );
        verifyNoInteractions(courseService);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("omittedOrNullUpdateCreditCases")
    void updateCourse_whenCreditIsOmittedOrNull_returns200(String caseName, String requestBody) throws Exception {
        CourseResponseDto response = sampleCourseResponse(1L, 3);
        given(courseService.updateCourse(eq(1L), any(CourseUpdateRequestDto.class)))
                .willReturn(response);

        mockMvc.perform(patch("/api/courses/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    static Stream<Arguments> omittedOrNullUpdateCreditCases() {
        return Stream.of(
                Arguments.of("과목 수정 시 학점을 생략하면 200", "{\"title\":\"알고리즘\"}"),
                Arguments.of("과목 수정 시 학점이 null이면 200", "{\"credit\":null}")
        );
    }

    @ParameterizedTest(name = "과목 수정 시 학점이 허용 범위 밖({0})이면 400")
    @ValueSource(ints = {0, 5, -1})
    void updateCourse_whenCreditIsOutOfRange_returns400ValidationFailed(int invalidCredit) throws Exception {
        String requestBody = "{\"credit\":" + invalidCredit + "}";

        expectError(
                mockMvc.perform(patch("/api/courses/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)),
                HttpStatus.BAD_REQUEST,
                "VALIDATION_FAILED",
                "학점은 1~4 사이로 입력해 주세요."
        );
        verifyNoInteractions(courseService);
    }

    @Test
    void updateCourse_whenCreditIsDecimal_returns400InvalidRequestWithoutTruncating() throws Exception {
        expectError(
                mockMvc.perform(patch("/api/courses/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"credit\":3.5}")),
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "요청 형식이 올바르지 않습니다."
        );
        verifyNoInteractions(courseService);
    }

    @ParameterizedTest(name = "과목 수정 시 유효한 학점({0})이면 200")
    @ValueSource(ints = {1, 2, 4})
    void updateCourse_whenCreditIsValid_returns200(int validCredit) throws Exception {
        CourseResponseDto response = sampleCourseResponse(1L, validCredit);
        given(courseService.updateCourse(eq(1L), any(CourseUpdateRequestDto.class)))
                .willReturn(response);

        mockMvc.perform(patch("/api/courses/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"credit\":" + validCredit + "}"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.credit").value(validCredit));
    }

    private ResultActions expectError(
            ResultActions actions,
            HttpStatus status,
            String code,
            String message
    ) throws Exception {
        return actions
                .andExpect(status().is(status.value()))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.message").value(message))
                .andExpect(jsonPath("$.*", hasSize(2)));
    }

    private CourseResponseDto sampleCourseResponse(Long id, Integer credit) {
        Course course = new Course();
        course.setId(id);
        course.setSemester("1학년 1학기");
        course.setTitle("자료구조");
        course.setProfessor("홍길동");
        course.setRoom("공학관 101");
        course.setCredit(credit);
        course.setIsMajor(false);
        course.setIsOnline(false);
        course.setCourseTimes(List.of(new CourseTime(0, 1, 2)));
        return new CourseResponseDto(course);
    }
}
