package com.timetable.server.controller;

import com.timetable.server.dto.CourseCreateRequestDto;
import com.timetable.server.dto.CourseGradeUpdateRequestDto;
import com.timetable.server.dto.CourseResponseDto;
import com.timetable.server.dto.CourseUpdateRequestDto;
import com.timetable.server.entity.Course;
import com.timetable.server.entity.CourseTime;
import com.timetable.server.entity.Grade;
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
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CourseController.class)
@ActiveProfiles("test")
class CourseValidationTest {

    private static final String VALID_CREATE_JSON = """
            {
              "semester": "1학년 1학기",
              "title": "자료구조",
              "professor": "홍길동",
              "room": "공학관 101",
              "isOnline": false,
              "credit": 3,
              "times": [
                { "dayOfWeek": 0, "timeStart": 1, "timeEnd": 2 }
              ]
            }
            """;

    private static final String VALID_UPDATE_JSON = """
            {
              "semester": "1학년 2학기",
              "title": "알고리즘"
            }
            """;

    private static final String VALID_GRADE_JSON = """
            {
              "letterGrade": "A+",
              "credit": 3,
              "isMajor": true
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CourseService courseService;

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidCreateBasicFieldCases")
    void createCourse_whenBasicFieldIsInvalid_returns400ValidationFailed(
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

    static Stream<Arguments> invalidCreateBasicFieldCases() {
        return Stream.of(
                Arguments.of(
                        "학기가 누락되면 400",
                        """
                        { "title": "자료구조", "isOnline": false, "credit": 3 }
                        """,
                        "학기를 입력해 주세요."
                ),
                Arguments.of(
                        "학기가 null이면 400",
                        """
                        { "semester": null, "title": "자료구조", "isOnline": false, "credit": 3 }
                        """,
                        "학기를 입력해 주세요."
                ),
                Arguments.of(
                        "학기가 빈 문자열이면 400",
                        """
                        { "semester": "", "title": "자료구조", "isOnline": false, "credit": 3 }
                        """,
                        "학기를 입력해 주세요."
                ),
                Arguments.of(
                        "학기가 공백만 있으면 400",
                        """
                        { "semester": "   ", "title": "자료구조", "isOnline": false, "credit": 3 }
                        """,
                        "학기를 입력해 주세요."
                ),
                Arguments.of(
                        "학기가 탭과 줄바꿈만 있으면 400",
                        """
                        { "semester": "\\t\\n ", "title": "자료구조", "isOnline": false, "credit": 3 }
                        """,
                        "학기를 입력해 주세요."
                ),
                Arguments.of(
                        "학기가 21자이면 400",
                        "{\"semester\":\"" + "가".repeat(21) + "\",\"title\":\"자료구조\",\"isOnline\":false,\"credit\":3}",
                        "학기는 20자 이하로 입력해 주세요."
                ),
                Arguments.of(
                        "과목명이 누락되면 400",
                        """
                        { "semester": "1학년 1학기", "isOnline": false, "credit": 3 }
                        """,
                        "과목명을 입력해 주세요."
                ),
                Arguments.of(
                        "과목명이 null이면 400",
                        """
                        { "semester": "1학년 1학기", "title": null, "isOnline": false, "credit": 3 }
                        """,
                        "과목명을 입력해 주세요."
                ),
                Arguments.of(
                        "과목명이 빈 문자열이면 400",
                        """
                        { "semester": "1학년 1학기", "title": "", "isOnline": false, "credit": 3 }
                        """,
                        "과목명을 입력해 주세요."
                ),
                Arguments.of(
                        "과목명이 공백만 있으면 400",
                        """
                        { "semester": "1학년 1학기", "title": "   ", "isOnline": false, "credit": 3 }
                        """,
                        "과목명을 입력해 주세요."
                ),
                Arguments.of(
                        "과목명이 101자이면 400",
                        "{\"semester\":\"1학년 1학기\",\"title\":\"" + "가".repeat(101) + "\",\"isOnline\":false,\"credit\":3}",
                        "과목명은 100자 이하로 입력해 주세요."
                ),
                Arguments.of(
                        "교수명이 51자이면 400",
                        "{\"semester\":\"1학년 1학기\",\"title\":\"자료구조\",\"professor\":\""
                                + "가".repeat(51) + "\",\"isOnline\":false,\"credit\":3}",
                        "교수명은 50자 이하로 입력해 주세요."
                ),
                Arguments.of(
                        "강의실이 51자이면 400",
                        "{\"semester\":\"1학년 1학기\",\"title\":\"자료구조\",\"room\":\""
                                + "가".repeat(51) + "\",\"isOnline\":false,\"credit\":3}",
                        "강의실은 50자 이하로 입력해 주세요."
                ),
                Arguments.of(
                        "온라인 여부가 누락되면 400",
                        """
                        { "semester": "1학년 1학기", "title": "자료구조", "credit": 3 }
                        """,
                        "온라인 여부를 입력해 주세요."
                ),
                Arguments.of(
                        "온라인 여부가 null이면 400",
                        """
                        { "semester": "1학년 1학기", "title": "자료구조", "isOnline": null, "credit": 3 }
                        """,
                        "온라인 여부를 입력해 주세요."
                )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidCreateTimeFieldCases")
    void createCourse_whenTimesFieldIsInvalid_returns400ValidationFailed(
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

    static Stream<Arguments> invalidCreateTimeFieldCases() {
        return Stream.of(
                Arguments.of(
                        "수업 시간 원소가 null이면 400",
                        createCourseWithTimesJson("[null]"),
                        "시간 정보가 올바르지 않습니다."
                ),
                Arguments.of(
                        "수업 시간 목록에 null 원소가 섞이면 400",
                        createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":1,\"timeEnd\":1}, null]"),
                        "시간 정보가 올바르지 않습니다."
                ),
                Arguments.of(
                        "수업 시간이 21개이면 400",
                        createCourseWithTimesJson(repeatedTimesJson(21)),
                        "수업 시간은 20개까지 입력할 수 있습니다."
                ),
                Arguments.of(
                        "요일이 누락되면 400",
                        createCourseWithTimesJson("[{\"timeStart\":1,\"timeEnd\":1}]"),
                        "요일은 월~금 중에서 선택해 주세요."
                ),
                Arguments.of(
                        "요일이 null이면 400",
                        createCourseWithTimesJson("[{\"dayOfWeek\":null,\"timeStart\":1,\"timeEnd\":1}]"),
                        "요일은 월~금 중에서 선택해 주세요."
                ),
                Arguments.of(
                        "요일이 -1이면 400",
                        createCourseWithTimesJson("[{\"dayOfWeek\":-1,\"timeStart\":1,\"timeEnd\":1}]"),
                        "요일은 월~금 중에서 선택해 주세요."
                ),
                Arguments.of(
                        "요일이 5이면 400",
                        createCourseWithTimesJson("[{\"dayOfWeek\":5,\"timeStart\":1,\"timeEnd\":1}]"),
                        "요일은 월~금 중에서 선택해 주세요."
                ),
                Arguments.of(
                        "시작 교시가 누락되면 400",
                        createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeEnd\":1}]"),
                        "시작 교시는 1~10 사이여야 합니다."
                ),
                Arguments.of(
                        "시작 교시가 null이면 400",
                        createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":null,\"timeEnd\":1}]"),
                        "시작 교시는 1~10 사이여야 합니다."
                ),
                Arguments.of(
                        "시작 교시가 0이면 400",
                        createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":0,\"timeEnd\":1}]"),
                        "시작 교시는 1~10 사이여야 합니다."
                ),
                Arguments.of(
                        "시작 교시가 11이면 400",
                        createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":11,\"timeEnd\":1}]"),
                        "시작 교시는 1~10 사이여야 합니다."
                ),
                Arguments.of(
                        "교시 수가 누락되면 400",
                        createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":1}]"),
                        "교시 수는 1 이상이어야 합니다."
                ),
                Arguments.of(
                        "교시 수가 null이면 400",
                        createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":1,\"timeEnd\":null}]"),
                        "교시 수는 1 이상이어야 합니다."
                ),
                Arguments.of(
                        "교시 수가 0이면 400",
                        createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":1,\"timeEnd\":0}]"),
                        "교시 수는 1 이상이어야 합니다."
                ),
                Arguments.of(
                        "교시 수가 음수이면 400",
                        createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":1,\"timeEnd\":-1}]"),
                        "교시 수는 1 이상이어야 합니다."
                ),
                Arguments.of(
                        "10교시 시작 2교시 수업(끝 11교시)이면 400",
                        createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":10,\"timeEnd\":2}]"),
                        "수업이 10교시를 넘을 수 없습니다."
                ),
                Arguments.of(
                        "9교시 시작 3교시 수업(끝 11교시)이면 400",
                        createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":9,\"timeEnd\":3}]"),
                        "수업이 10교시를 넘을 수 없습니다."
                ),
                Arguments.of(
                        "2교시 시작 10교시 수업(끝 11교시)이면 400",
                        createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":2,\"timeEnd\":10}]"),
                        "수업이 10교시를 넘을 수 없습니다."
                )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("validCreateBoundaryCases")
    void createCourse_whenBoundaryOrOptionalFieldsAreValid_returns201(
            String caseName,
            String requestBody
    ) throws Exception {
        CourseResponseDto response = sampleCourseResponse(1L, "자료구조", "A+");
        given(courseService.createCourse(any(CourseCreateRequestDto.class)))
                .willReturn(response);

        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    static Stream<Arguments> validCreateBoundaryCases() {
        return Stream.of(
                Arguments.of(
                        "학기 20자 경계값 통과",
                        "{\"semester\":\"" + "가".repeat(20) + "\",\"title\":\"자료구조\",\"isOnline\":false,\"credit\":3}"
                ),
                Arguments.of(
                        "과목명 100자 경계값 통과",
                        "{\"semester\":\"1학년 1학기\",\"title\":\"" + "가".repeat(100) + "\",\"isOnline\":false,\"credit\":3}"
                ),
                Arguments.of(
                        "교수명 50자 경계값 통과",
                        "{\"semester\":\"1학년 1학기\",\"title\":\"자료구조\",\"professor\":\""
                                + "가".repeat(50) + "\",\"isOnline\":false,\"credit\":3}"
                ),
                Arguments.of(
                        "강의실 50자 경계값 통과",
                        "{\"semester\":\"1학년 1학기\",\"title\":\"자료구조\",\"room\":\""
                                + "가".repeat(50) + "\",\"isOnline\":false,\"credit\":3}"
                ),
                Arguments.of(
                        "교수명과 강의실 생략 통과",
                        """
                        { "semester": "1학년 1학기", "title": "자료구조", "isOnline": true, "credit": 3 }
                        """
                ),
                Arguments.of(
                        "전공 여부 생략 통과",
                        """
                        { "semester": "1학년 1학기", "title": "자료구조", "isOnline": false, "credit": 3 }
                        """
                ),
                Arguments.of(
                        "전공 여부 false 전달 통과",
                        """
                        { "semester": "1학년 1학기", "title": "자료구조", "isOnline": false, "credit": 3, "isMajor": false }
                        """
                ),
                Arguments.of(
                        "전공 여부 true 전달 통과",
                        """
                        { "semester": "1학년 1학기", "title": "자료구조", "isOnline": false, "credit": 3, "isMajor": true }
                        """
                ),
                Arguments.of(
                        "수업 시간 생략 통과",
                        """
                        { "semester": "1학년 1학기", "title": "온라인강의", "isOnline": true, "credit": 3 }
                        """
                ),
                Arguments.of(
                        "수업 시간 null 통과",
                        """
                        { "semester": "1학년 1학기", "title": "온라인강의", "isOnline": true, "credit": 3, "times": null }
                        """
                ),
                Arguments.of(
                        "수업 시간 빈 배열 통과",
                        createCourseWithTimesJson("[]")
                ),
                Arguments.of(
                        "수업 시간 20개 경계값 통과",
                        createCourseWithTimesJson(repeatedTimesJson(20))
                ),
                Arguments.of(
                        "요일 0(월) 경계값 통과",
                        createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":1,\"timeEnd\":1}]")
                ),
                Arguments.of(
                        "요일 4(금) 경계값 통과",
                        createCourseWithTimesJson("[{\"dayOfWeek\":4,\"timeStart\":1,\"timeEnd\":1}]")
                ),
                Arguments.of(
                        "10교시 시작 1교시 수업(끝 10교시) 경계값 통과",
                        createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":10,\"timeEnd\":1}]")
                ),
                Arguments.of(
                        "9교시 시작 2교시 수업(끝 10교시) 경계값 통과",
                        createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":9,\"timeEnd\":2}]")
                ),
                Arguments.of(
                        "1교시 시작 10교시 수업(끝 10교시) 경계값 통과",
                        createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":1,\"timeEnd\":10}]")
                )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidUpdateCases")
    void updateCourse_whenProvidedFieldIsInvalid_returns400ValidationFailed(
            String caseName,
            String requestBody,
            String expectedMessage
    ) throws Exception {
        expectError(
                mockMvc.perform(patch("/api/courses/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)),
                HttpStatus.BAD_REQUEST,
                "VALIDATION_FAILED",
                expectedMessage
        );
        verifyNoInteractions(courseService);
    }

    static Stream<Arguments> invalidUpdateCases() {
        return Stream.of(
                Arguments.of(
                        "수정 학기가 빈 문자열이면 400",
                        """
                        { "semester": "" }
                        """,
                        "학기를 입력해 주세요."
                ),
                Arguments.of(
                        "수정 학기가 공백만 있으면 400",
                        """
                        { "semester": "   " }
                        """,
                        "학기를 입력해 주세요."
                ),
                Arguments.of(
                        "수정 학기가 탭과 줄바꿈만 있으면 400",
                        """
                        { "semester": "\\t\\n " }
                        """,
                        "학기를 입력해 주세요."
                ),
                Arguments.of(
                        "수정 학기가 21자이면 400",
                        "{\"semester\":\"" + "가".repeat(21) + "\"}",
                        "학기는 20자 이하로 입력해 주세요."
                ),
                Arguments.of(
                        "수정 과목명이 빈 문자열이면 400",
                        """
                        { "title": "" }
                        """,
                        "과목명을 입력해 주세요."
                ),
                Arguments.of(
                        "수정 과목명이 공백만 있으면 400",
                        """
                        { "title": "   " }
                        """,
                        "과목명을 입력해 주세요."
                ),
                Arguments.of(
                        "수정 과목명이 101자이면 400",
                        "{\"title\":\"" + "가".repeat(101) + "\"}",
                        "과목명은 100자 이하로 입력해 주세요."
                ),
                Arguments.of(
                        "수정 교수명이 51자이면 400",
                        "{\"professor\":\"" + "가".repeat(51) + "\"}",
                        "교수명은 50자 이하로 입력해 주세요."
                ),
                Arguments.of(
                        "수정 강의실이 51자이면 400",
                        "{\"room\":\"" + "가".repeat(51) + "\"}",
                        "강의실은 50자 이하로 입력해 주세요."
                ),
                Arguments.of(
                        "수정 수업 시간 원소가 null이면 400",
                        """
                        { "times": [null] }
                        """,
                        "시간 정보가 올바르지 않습니다."
                ),
                Arguments.of(
                        "수정 수업 시간이 21개이면 400",
                        "{\"times\":" + repeatedTimesJson(21) + "}",
                        "수업 시간은 20개까지 입력할 수 있습니다."
                ),
                Arguments.of(
                        "수정 요일이 null이면 400",
                        """
                        { "times": [{ "dayOfWeek": null, "timeStart": 1, "timeEnd": 1 }] }
                        """,
                        "요일은 월~금 중에서 선택해 주세요."
                ),
                Arguments.of(
                        "수정 요일이 -1이면 400",
                        """
                        { "times": [{ "dayOfWeek": -1, "timeStart": 1, "timeEnd": 1 }] }
                        """,
                        "요일은 월~금 중에서 선택해 주세요."
                ),
                Arguments.of(
                        "수정 요일이 5이면 400",
                        """
                        { "times": [{ "dayOfWeek": 5, "timeStart": 1, "timeEnd": 1 }] }
                        """,
                        "요일은 월~금 중에서 선택해 주세요."
                ),
                Arguments.of(
                        "수정 시작 교시가 null이면 400",
                        """
                        { "times": [{ "dayOfWeek": 0, "timeStart": null, "timeEnd": 1 }] }
                        """,
                        "시작 교시는 1~10 사이여야 합니다."
                ),
                Arguments.of(
                        "수정 시작 교시가 0이면 400",
                        """
                        { "times": [{ "dayOfWeek": 0, "timeStart": 0, "timeEnd": 1 }] }
                        """,
                        "시작 교시는 1~10 사이여야 합니다."
                ),
                Arguments.of(
                        "수정 시작 교시가 11이면 400",
                        """
                        { "times": [{ "dayOfWeek": 0, "timeStart": 11, "timeEnd": 1 }] }
                        """,
                        "시작 교시는 1~10 사이여야 합니다."
                ),
                Arguments.of(
                        "수정 교시 수가 null이면 400",
                        """
                        { "times": [{ "dayOfWeek": 0, "timeStart": 1, "timeEnd": null }] }
                        """,
                        "교시 수는 1 이상이어야 합니다."
                ),
                Arguments.of(
                        "수정 교시 수가 0이면 400",
                        """
                        { "times": [{ "dayOfWeek": 0, "timeStart": 1, "timeEnd": 0 }] }
                        """,
                        "교시 수는 1 이상이어야 합니다."
                ),
                Arguments.of(
                        "수정 수업이 10교시를 넘으면(10+2-1=11) 400",
                        """
                        { "times": [{ "dayOfWeek": 0, "timeStart": 10, "timeEnd": 2 }] }
                        """,
                        "수업이 10교시를 넘을 수 없습니다."
                ),
                Arguments.of(
                        "수정 수업이 10교시를 넘으면(9+3-1=11) 400",
                        """
                        { "times": [{ "dayOfWeek": 4, "timeStart": 9, "timeEnd": 3 }] }
                        """,
                        "수업이 10교시를 넘을 수 없습니다."
                )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("validUpdateCases")
    void updateCourse_whenBodyIsEmptyOrFieldsOmittedOrAtBoundary_returns200(
            String caseName,
            String requestBody
    ) throws Exception {
        CourseResponseDto response = sampleCourseResponse(1L, "알고리즘", "A+");
        given(courseService.updateCourse(eq(1L), any(CourseUpdateRequestDto.class)))
                .willReturn(response);

        mockMvc.perform(patch("/api/courses/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    static Stream<Arguments> validUpdateCases() {
        return Stream.of(
                Arguments.of("빈 본문 {}이면 200", "{}"),
                Arguments.of("과목명만 보내고 나머지 생략하면 200", "{\"title\":\"알고리즘\"}"),
                Arguments.of("학기만 보내고 나머지 생략하면 200", "{\"semester\":\"1학년 2학기\"}"),
                Arguments.of("온라인 여부만 보내고 나머지 생략하면 200", "{\"isOnline\":true}"),
                Arguments.of(
                        "모든 필드가 null이면 200",
                        """
                        {
                          "semester": null,
                          "title": null,
                          "professor": null,
                          "room": null,
                          "isOnline": null,
                          "times": null
                        }
                        """
                ),
                Arguments.of("수정 학기 20자 경계값 통과", "{\"semester\":\"" + "가".repeat(20) + "\"}"),
                Arguments.of("수정 과목명 100자 경계값 통과", "{\"title\":\"" + "가".repeat(100) + "\"}"),
                Arguments.of("수정 교수명 50자 경계값 통과", "{\"professor\":\"" + "가".repeat(50) + "\"}"),
                Arguments.of("수정 강의실 50자 경계값 통과", "{\"room\":\"" + "가".repeat(50) + "\"}"),
                Arguments.of("수정 수업 시간 빈 배열 통과", "{\"times\":[]}"),
                Arguments.of("수정 수업 시간 20개 경계값 통과", "{\"times\":" + repeatedTimesJson(20) + "}"),
                Arguments.of(
                        "수정 요일 0·시작 1·교시 수 1 경계값 통과",
                        "{\"times\":[{\"dayOfWeek\":0,\"timeStart\":1,\"timeEnd\":1}]}"
                ),
                Arguments.of(
                        "수정 요일 4·10교시 시작 1교시 수업(끝 10교시) 경계값 통과",
                        "{\"times\":[{\"dayOfWeek\":4,\"timeStart\":10,\"timeEnd\":1}]}"
                )
        );
    }

    @ParameterizedTest(name = "허용되지 않은 성적 문자열({0})이면 400")
    @ValueSource(strings = {"", "   ", "A", "a+", "A++", "B-", "E", "S", "PASS", "A+ "})
    void updateCourseGrade_whenLetterGradeIsNotInAllowedValues_returns400ValidationFailed(
            String invalidLetterGrade
    ) throws Exception {
        String requestBody = "{\"letterGrade\":\"" + invalidLetterGrade + "\",\"credit\":3,\"isMajor\":true}";

        expectError(
                mockMvc.perform(patch("/api/courses/1/grade")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)),
                HttpStatus.BAD_REQUEST,
                "VALIDATION_FAILED",
                "성적 값이 올바르지 않습니다."
        );
        verifyNoInteractions(courseService);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidGradeCreditAndMajorCases")
    void updateCourseGrade_whenCreditOrIsMajorIsInvalid_returns400ValidationFailed(
            String caseName,
            String requestBody,
            String expectedMessage
    ) throws Exception {
        expectError(
                mockMvc.perform(patch("/api/courses/1/grade")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)),
                HttpStatus.BAD_REQUEST,
                "VALIDATION_FAILED",
                expectedMessage
        );
        verifyNoInteractions(courseService);
    }

    static Stream<Arguments> invalidGradeCreditAndMajorCases() {
        return Stream.of(
                Arguments.of(
                        "학점이 누락되면 400",
                        """
                        { "letterGrade": "A+", "isMajor": true }
                        """,
                        "학점을 입력해 주세요."
                ),
                Arguments.of(
                        "학점이 null이면 400",
                        """
                        { "letterGrade": "A+", "credit": null, "isMajor": true }
                        """,
                        "학점을 입력해 주세요."
                ),
                Arguments.of(
                        "학점이 0이면 400",
                        """
                        { "letterGrade": "A+", "credit": 0, "isMajor": true }
                        """,
                        "학점은 1~4 사이로 입력해 주세요."
                ),
                Arguments.of(
                        "학점이 음수이면 400",
                        """
                        { "letterGrade": "A+", "credit": -1, "isMajor": true }
                        """,
                        "학점은 1~4 사이로 입력해 주세요."
                ),
                Arguments.of(
                        "학점이 5이면 400",
                        """
                        { "letterGrade": "A+", "credit": 5, "isMajor": true }
                        """,
                        "학점은 1~4 사이로 입력해 주세요."
                ),
                Arguments.of(
                        "전공 여부가 누락되면 400",
                        """
                        { "letterGrade": "A+", "credit": 3 }
                        """,
                        "전공 여부를 입력해 주세요."
                ),
                Arguments.of(
                        "전공 여부가 null이면 400",
                        """
                        { "letterGrade": "A+", "credit": 3, "isMajor": null }
                        """,
                        "전공 여부를 입력해 주세요."
                )
        );
    }

    @ParameterizedTest(name = "허용된 성적 문자열({0})이면 200")
    @ValueSource(strings = {"A+", "A0", "B+", "B0", "C+", "C0", "D+", "D0", "F", "P", "NP"})
    void updateCourseGrade_whenLetterGradeIsAllowed_returns200(String validLetterGrade) throws Exception {
        CourseResponseDto response = sampleCourseResponse(1L, "자료구조", "A+");
        given(courseService.updateGrade(eq(1L), any(CourseGradeUpdateRequestDto.class)))
                .willReturn(response);

        String requestBody = "{\"letterGrade\":\"" + validLetterGrade + "\",\"credit\":3,\"isMajor\":true}";

        mockMvc.perform(patch("/api/courses/1/grade")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("validGradeBoundaryCases")
    void updateCourseGrade_whenCreditAndIsMajorAreAtBoundary_returns200(
            String caseName,
            String requestBody
    ) throws Exception {
        CourseResponseDto response = sampleCourseResponse(1L, "자료구조", "A+");
        given(courseService.updateGrade(eq(1L), any(CourseGradeUpdateRequestDto.class)))
                .willReturn(response);

        mockMvc.perform(patch("/api/courses/1/grade")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    static Stream<Arguments> validGradeBoundaryCases() {
        return Stream.of(
                Arguments.of("학점 1 하한 경계값 통과", "{\"letterGrade\":\"A+\",\"credit\":1,\"isMajor\":true}"),
                Arguments.of("학점 4 상한 경계값 통과", "{\"letterGrade\":\"A+\",\"credit\":4,\"isMajor\":true}"),
                Arguments.of("전공 여부 false 통과", "{\"letterGrade\":\"B0\",\"credit\":2,\"isMajor\":false}")
        );
    }

    @Test
    void updateCourseGrade_whenCreditIsDecimal_returns400InvalidRequestWithoutTruncating() throws Exception {
        String decimalCreditJson = """
                {
                  "letterGrade": "A+",
                  "credit": 3.5,
                  "isMajor": true
                }
                """;

        expectError(
                mockMvc.perform(patch("/api/courses/1/grade")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(decimalCreditJson)),
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "요청 형식이 올바르지 않습니다."
        );
        verifyNoInteractions(courseService);
    }

    @Test
    void createCourse_whenMultipleFieldsFailValidation_returnsFirstMessageByAlphabeticalFieldName() throws Exception {
        // 위반 필드: isOnline, semester, title -> 알파벳순 첫 번째인 isOnline 메시지 하나만 반환한다.
        String multipleInvalidJson = """
                {
                  "semester": "",
                  "title": "",
                  "isOnline": null,
                  "credit": 3
                }
                """;

        expectError(
                mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(multipleInvalidJson)),
                HttpStatus.BAD_REQUEST,
                "VALIDATION_FAILED",
                "온라인 여부를 입력해 주세요."
        );
        verifyNoInteractions(courseService);
    }

    @Test
    void createCourse_withValidRequest_returns201() throws Exception {
        CourseResponseDto response = sampleCourseResponse(1L, "자료구조", "A+");
        given(courseService.createCourse(any(CourseCreateRequestDto.class)))
                .willReturn(response);

        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CREATE_JSON))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void getAllCourses_withValidRequest_returns200() throws Exception {
        List<CourseResponseDto> responses = List.of(sampleCourseResponse(1L, "자료구조", "A+"));
        given(courseService.getAllCourses())
                .willReturn(responses);

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void updateCourse_withValidRequest_returns200() throws Exception {
        CourseResponseDto response = sampleCourseResponse(1L, "알고리즘", "A+");
        given(courseService.updateCourse(eq(1L), any(CourseUpdateRequestDto.class)))
                .willReturn(response);

        mockMvc.perform(patch("/api/courses/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_UPDATE_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void updateCourseGrade_withValidRequest_returns200() throws Exception {
        CourseResponseDto response = sampleCourseResponse(1L, "자료구조", "A+");
        given(courseService.updateGrade(eq(1L), any(CourseGradeUpdateRequestDto.class)))
                .willReturn(response);

        mockMvc.perform(patch("/api/courses/1/grade")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_GRADE_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void deleteCourse_withValidRequest_returns204() throws Exception {
        willDoNothing().given(courseService).deleteCourse(1L);

        mockMvc.perform(delete("/api/courses/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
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

    private static String createCourseWithTimesJson(String timesJsonArray) {
        return "{\"semester\":\"1학년 1학기\",\"title\":\"자료구조\",\"isOnline\":false,\"credit\":3,\"times\":" + timesJsonArray + "}";
    }

    private static String repeatedTimesJson(int count) {
        return IntStream.range(0, count)
                .mapToObj(i -> "{\"dayOfWeek\":0,\"timeStart\":1,\"timeEnd\":1}")
                .collect(Collectors.joining(",", "[", "]"));
    }

    private CourseResponseDto sampleCourseResponse(Long id, String title, String gradeLetter) {
        Course course = new Course();
        course.setId(id);
        course.setSemester("1학년 1학기");
        course.setTitle(title);
        course.setProfessor("홍길동");
        course.setRoom("공학관 101");
        course.setCredit(3);
        course.setIsMajor(true);
        course.setIsOnline(false);
        course.setGrade(gradeLetter != null ? Grade.fromLetter(gradeLetter) : null);
        course.setCourseTimes(List.of(new CourseTime(0, 1, 2)));
        return new CourseResponseDto(course);
    }
}
