package com.timetable.server.controller;

import com.timetable.server.dto.CourseCreateRequestDto;
import com.timetable.server.dto.CourseGradeUpdateRequestDto;
import com.timetable.server.dto.CourseResponseDto;
import com.timetable.server.dto.CourseUpdateRequestDto;
import com.timetable.server.entity.Course;
import com.timetable.server.entity.CourseTime;
import com.timetable.server.entity.Grade;
import com.timetable.server.exception.ApiException;
import com.timetable.server.exception.ErrorCode;
import com.timetable.server.service.CourseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CourseController.class)
@ActiveProfiles("test")
class CourseControllerTest {

    private static final String VALID_COURSE_JSON = """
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

    private static final String VALID_GRADE_JSON = """
            {
              "letterGrade": "B+",
              "credit": 3,
              "isMajor": true
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CourseService courseService;

    @Test
    void createCourse_returns201AndCreatedCourseBody() throws Exception {
        CourseResponseDto response = sampleCourseResponse(1L, "자료구조", "A+");
        given(courseService.createCourse(any(CourseCreateRequestDto.class)))
                .willReturn(response);

        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_COURSE_JSON))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.semester").value("1학년 1학기"))
                .andExpect(jsonPath("$.title").value("자료구조"))
                .andExpect(jsonPath("$.times", hasSize(1)))
                .andExpect(jsonPath("$.times[0].timeEnd").value(2));
    }

    @Test
    void getAllCourses_returns200AndCourseList() throws Exception {
        List<CourseResponseDto> responses = List.of(sampleCourseResponse(1L, "자료구조", "A+"));
        given(courseService.getAllCourses())
                .willReturn(responses);

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].title").value("자료구조"));
    }

    @Test
    void getAllCourses_whenEmpty_returns200AndEmptyArray() throws Exception {
        given(courseService.getAllCourses()).willReturn(List.of());

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void updateCourse_returns200AndUpdatedCourseBody() throws Exception {
        CourseResponseDto response = sampleCourseResponse(1L, "알고리즘", "A+");
        given(courseService.updateCourse(eq(1L), any(CourseUpdateRequestDto.class)))
                .willReturn(response);

        mockMvc.perform(patch("/api/courses/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_COURSE_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("알고리즘"));
    }

    @Test
    void deleteCourse_returns204WithEmptyBody() throws Exception {
        willDoNothing().given(courseService).deleteCourse(1L);

        mockMvc.perform(delete("/api/courses/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }

    @Test
    void updateCourseGrade_returns200AndUpdatedCourseBody() throws Exception {
        CourseResponseDto response = sampleCourseResponse(1L, "자료구조", "B+");
        given(courseService.updateGrade(eq(1L), any(CourseGradeUpdateRequestDto.class)))
                .willReturn(response);

        mockMvc.perform(patch("/api/courses/1/grade")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_GRADE_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.grade").value("B+"));
    }

    @Test
    void updateCourse_whenCourseNotFound_returns404WithCourseNotFoundError() throws Exception {
        given(courseService.updateCourse(eq(999L), any(CourseUpdateRequestDto.class)))
                .willThrow(new ApiException(ErrorCode.COURSE_NOT_FOUND));

        expectError(
                mockMvc.perform(patch("/api/courses/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_COURSE_JSON)),
                HttpStatus.NOT_FOUND,
                "COURSE_NOT_FOUND",
                "과목을 찾을 수 없습니다."
        );
    }

    @Test
    void deleteCourse_whenCourseNotFound_returns404WithCourseNotFoundError() throws Exception {
        willThrow(new ApiException(ErrorCode.COURSE_NOT_FOUND))
                .given(courseService).deleteCourse(999L);

        expectError(
                mockMvc.perform(delete("/api/courses/999")),
                HttpStatus.NOT_FOUND,
                "COURSE_NOT_FOUND",
                "과목을 찾을 수 없습니다."
        );
    }

    @Test
    void deleteCourse_whenIdIsZero_returns404WithCourseNotFoundError() throws Exception {
        willThrow(new ApiException(ErrorCode.COURSE_NOT_FOUND))
                .given(courseService).deleteCourse(0L);

        expectError(
                mockMvc.perform(delete("/api/courses/0")),
                HttpStatus.NOT_FOUND,
                "COURSE_NOT_FOUND",
                "과목을 찾을 수 없습니다."
        );
    }

    @Test
    void updateCourseGrade_whenCourseNotFound_returns404WithCourseNotFoundError() throws Exception {
        given(courseService.updateGrade(eq(999L), any(CourseGradeUpdateRequestDto.class)))
                .willThrow(new ApiException(ErrorCode.COURSE_NOT_FOUND));

        expectError(
                mockMvc.perform(patch("/api/courses/999/grade")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_GRADE_JSON)),
                HttpStatus.NOT_FOUND,
                "COURSE_NOT_FOUND",
                "과목을 찾을 수 없습니다."
        );
    }

    @Test
    void createCourse_whenJsonIsMalformed_returns400InvalidRequest() throws Exception {
        expectError(
                mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"title\": \"자료구조\"")),
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "요청 형식이 올바르지 않습니다."
        );
    }

    @Test
    void createCourse_whenBodyFieldTypeMismatches_returns400InvalidRequest() throws Exception {
        String wrongTypeJson = """
                {
                  "semester": "1학년 1학기",
                  "title": "자료구조",
                  "isOnline": false,
                  "credit": 3,
                  "times": [
                    { "dayOfWeek": "월", "timeStart": 1, "timeEnd": 2 }
                  ]
                }
                """;

        expectError(
                mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(wrongTypeJson)),
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "요청 형식이 올바르지 않습니다."
        );
    }

    @Test
    void updateCourse_whenIdIsNotNumeric_returns400InvalidRequest() throws Exception {
        expectError(
                mockMvc.perform(patch("/api/courses/abc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_COURSE_JSON)),
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "요청 형식이 올바르지 않습니다."
        );
    }

    @Test
    void deleteCourse_whenIdOverflowsLong_returns400InvalidRequest() throws Exception {
        expectError(
                mockMvc.perform(delete("/api/courses/99999999999999999999")),
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "요청 형식이 올바르지 않습니다."
        );
    }

    @Test
    void updateCourseGrade_whenIdIsNotNumeric_returns400InvalidRequest() throws Exception {
        expectError(
                mockMvc.perform(patch("/api/courses/abc/grade")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_GRADE_JSON)),
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "요청 형식이 올바르지 않습니다."
        );
    }

    @Test
    void createCourse_whenContentTypeIsNotJson_returns415UnsupportedMediaType() throws Exception {
        expectError(
                mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("plain text body")),
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "UNSUPPORTED_MEDIA_TYPE",
                "요청 형식은 JSON이어야 합니다."
        );
    }

    @Test
    void getAllCourses_whenServiceThrowsRuntimeException_returns500WithoutInternalDetails() throws Exception {
        given(courseService.getAllCourses())
                .willThrow(new IllegalStateException("DB error: SELECT * FROM course at com.timetable.server"));

        MvcResult result = expectError(
                mockMvc.perform(get("/api/courses")),
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_ERROR",
                "서버에 문제가 생겼습니다. 잠시 후 다시 시도해 주세요."
        ).andReturn();

        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(body).doesNotContain(
                "IllegalStateException",
                "RuntimeException",
                "Exception",
                "java.",
                "at com.",
                "SELECT",
                "SQL",
                "DB error"
        );
    }

    @Test
    void getCourseById_returns405MethodNotAllowed() throws Exception {
        expectError(
                mockMvc.perform(get("/api/courses/1")),
                HttpStatus.METHOD_NOT_ALLOWED,
                "METHOD_NOT_ALLOWED",
                "지원하지 않는 요청 방식입니다."
        );
    }

    // PATCH/DELETE /api/courses/{id} 경로와 겹쳐 GET /api/courses/{semester} 삭제 후 405로 거부된다.
    @Test
    void getCoursesByRemovedSemesterPath_returns405MethodNotAllowed() throws Exception {
        expectError(
                mockMvc.perform(get("/api/courses/{semester}", "1학년")),
                HttpStatus.METHOD_NOT_ALLOWED,
                "METHOD_NOT_ALLOWED",
                "지원하지 않는 요청 방식입니다."
        );
    }

    @Test
    void requestUnknownPath_returns404NotFound() throws Exception {
        expectError(
                mockMvc.perform(get("/api/unknown")),
                HttpStatus.NOT_FOUND,
                "NOT_FOUND",
                "요청한 주소를 찾을 수 없습니다."
        );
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
