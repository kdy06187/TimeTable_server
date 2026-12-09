package com.timetable.server.controller;

import com.timetable.server.dto.CourseCreateRequestDto;
import com.timetable.server.dto.CourseResponseDto;
import com.timetable.server.dto.CourseUpdateRequestDto;
import com.timetable.server.entity.Course;
import com.timetable.server.entity.CourseTime;
import com.timetable.server.service.CourseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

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
class CourseTimeOverflowValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CourseService courseService;

    @Test
    void createCourse_whenTimeStartIs1AndTimeEndIs10_returns201() throws Exception {
        CourseResponseDto response = sampleCourseResponse(1L);
        given(courseService.createCourse(any(CourseCreateRequestDto.class)))
                .willReturn(response);

        String requestBody = createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":1,\"timeEnd\":10}]");

        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @Test
    void createCourse_whenTimeEndIs11_returns400ValidationFailedWithPeriodRangeMessage() throws Exception {
        String requestBody = createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":1,\"timeEnd\":11}]");

        expectError(
                mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)),
                HttpStatus.BAD_REQUEST,
                "VALIDATION_FAILED",
                "교시 수는 1~10 사이여야 합니다."
        );
        verifyNoInteractions(courseService);
    }

    @Test
    void createCourse_whenTimeStartIs10AndTimeEndIsIntMax_returns400ValidationFailedWithoutOverflow() throws Exception {
        String requestBody = createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":10,\"timeEnd\":2147483647}]");

        expectValidationFailed(
                mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
        );
        verifyNoInteractions(courseService);
    }

    @Test
    void createCourse_whenTimeStartIs1AndTimeEndIsIntMax_returns400ValidationFailed() throws Exception {
        String requestBody = createCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":1,\"timeEnd\":2147483647}]");

        expectValidationFailed(
                mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
        );
        verifyNoInteractions(courseService);
    }

    @Test
    void updateCourse_whenTimeStartIs1AndTimeEndIs10_returns200() throws Exception {
        CourseResponseDto response = sampleCourseResponse(1L);
        given(courseService.updateCourse(eq(1L), any(CourseUpdateRequestDto.class)))
                .willReturn(response);

        String requestBody = updateCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":1,\"timeEnd\":10}]");

        mockMvc.perform(patch("/api/courses/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @Test
    void updateCourse_whenTimeEndIs11_returns400ValidationFailedWithPeriodRangeMessage() throws Exception {
        String requestBody = updateCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":1,\"timeEnd\":11}]");

        expectError(
                mockMvc.perform(patch("/api/courses/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)),
                HttpStatus.BAD_REQUEST,
                "VALIDATION_FAILED",
                "교시 수는 1~10 사이여야 합니다."
        );
        verifyNoInteractions(courseService);
    }

    @Test
    void updateCourse_whenTimeStartIs10AndTimeEndIsIntMax_returns400ValidationFailedWithoutOverflow() throws Exception {
        String requestBody = updateCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":10,\"timeEnd\":2147483647}]");

        expectValidationFailed(
                mockMvc.perform(patch("/api/courses/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
        );
        verifyNoInteractions(courseService);
    }

    @Test
    void updateCourse_whenTimeStartIs1AndTimeEndIsIntMax_returns400ValidationFailed() throws Exception {
        String requestBody = updateCourseWithTimesJson("[{\"dayOfWeek\":0,\"timeStart\":1,\"timeEnd\":2147483647}]");

        expectValidationFailed(
                mockMvc.perform(patch("/api/courses/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
        );
        verifyNoInteractions(courseService);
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

    private ResultActions expectValidationFailed(ResultActions actions) throws Exception {
        return actions
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.*", hasSize(2)));
    }

    private static String createCourseWithTimesJson(String timesJsonArray) {
        return "{\"semester\":\"1학년 1학기\",\"title\":\"자료구조\",\"isOnline\":false,\"credit\":3,\"times\":" + timesJsonArray + "}";
    }

    private static String updateCourseWithTimesJson(String timesJsonArray) {
        return "{\"times\":" + timesJsonArray + "}";
    }

    private CourseResponseDto sampleCourseResponse(Long id) {
        Course course = new Course();
        course.setId(id);
        course.setSemester("1학년 1학기");
        course.setTitle("자료구조");
        course.setProfessor("홍길동");
        course.setRoom("공학관 101");
        course.setCredit(3);
        course.setIsMajor(false);
        course.setIsOnline(false);
        course.setCourseTimes(List.of(new CourseTime(0, 1, 10)));
        return new CourseResponseDto(course);
    }
}
