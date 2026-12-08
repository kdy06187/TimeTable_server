package com.timetable.server.controller;

import com.timetable.server.dto.SemesterGradeSummaryResponseDto;
import com.timetable.server.entity.SemesterGradeSummary;
import com.timetable.server.service.GradeService;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GradeController.class)
@ActiveProfiles("test")
class GradeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GradeService gradeService;

    @Test
    void getSemesterSummary_returns200AndSummaryBody() throws Exception {
        given(gradeService.getSemesterSummary("1학년 1학기"))
                .willReturn(summaryResponse("1학년 1학기", 4.5, 3));

        mockMvc.perform(get("/api/grades/summary").param("semester", "1학년 1학기"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.semester").value("1학년 1학기"))
                .andExpect(jsonPath("$.totalGpa").value(4.5))
                .andExpect(jsonPath("$.totalEarnedCredits").value(3));
    }

    @Test
    void getSemesterSummary_whenNoCoursesInSemester_returns200WithZeroValues() throws Exception {
        given(gradeService.getSemesterSummary("4학년 2학기"))
                .willReturn(summaryResponse("4학년 2학기", 0.0, 0));

        mockMvc.perform(get("/api/grades/summary").param("semester", "4학년 2학기"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.semester").value("4학년 2학기"))
                .andExpect(jsonPath("$.totalGpa").value(0.0))
                .andExpect(jsonPath("$.totalEarnedCredits").value(0));
    }

    @Test
    void getSemesterSummary_whenSemesterQueryParamIsMissing_returns400InvalidRequest() throws Exception {
        expectError(
                mockMvc.perform(get("/api/grades/summary")),
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "학기를 입력해 주세요."
        );
    }

    @Test
    void getSemesterSummary_whenServiceThrowsRuntimeException_returns500WithoutInternalDetails() throws Exception {
        given(gradeService.getSemesterSummary("1학년 1학기"))
                .willThrow(new RuntimeException("SQL failure: SELECT * FROM semester_grade_summary"));

        MvcResult result = expectError(
                mockMvc.perform(get("/api/grades/summary").param("semester", "1학년 1학기")),
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_ERROR",
                "서버에 문제가 생겼습니다. 잠시 후 다시 시도해 주세요."
        ).andReturn();

        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(body).doesNotContain(
                "RuntimeException",
                "Exception",
                "java.",
                "at com.",
                "SELECT",
                "SQL"
        );
    }

    @Test
    void getSemesterSummary_usingRemovedPathVariableRoute_returns404NotFound() throws Exception {
        expectError(
                mockMvc.perform(get("/api/grades/{semester}/summary", "1학년 1학기")),
                HttpStatus.NOT_FOUND,
                "NOT_FOUND",
                "요청한 주소를 찾을 수 없습니다."
        );
    }

    @Test
    void postSemesterSummary_returns405MethodNotAllowed() throws Exception {
        expectError(
                mockMvc.perform(post("/api/grades/summary").param("semester", "1학년 1학기")),
                HttpStatus.METHOD_NOT_ALLOWED,
                "METHOD_NOT_ALLOWED",
                "지원하지 않는 요청 방식입니다."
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

    private SemesterGradeSummaryResponseDto summaryResponse(String semester, double gpa, int earnedCredits) {
        SemesterGradeSummary summary = new SemesterGradeSummary(semester);
        summary.setTotalGpa(gpa);
        summary.setTotalEarnedCredits(earnedCredits);
        return new SemesterGradeSummaryResponseDto(summary);
    }
}
