package com.timetable.server.controller;

import com.timetable.server.dto.SemesterGradeSummaryResponseDto;
import com.timetable.server.entity.SemesterGradeSummary;
import com.timetable.server.service.GradeService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.stream.Stream;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GradeController.class)
@ActiveProfiles("test")
class GradeSummaryValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GradeService gradeService;

    @Test
    void getSemesterSummary_whenSemesterQueryParamIsMissing_returns400InvalidRequest() throws Exception {
        expectError(
                mockMvc.perform(get("/api/grades/summary")),
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "학기를 입력해 주세요."
        );
        verifyNoInteractions(gradeService);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidSemesterParams")
    void getSemesterSummary_whenSemesterQueryParamIsInvalid_returns400ValidationFailed(
            String caseName,
            String semester,
            String expectedMessage
    ) throws Exception {
        expectError(
                mockMvc.perform(get("/api/grades/summary").param("semester", semester)),
                HttpStatus.BAD_REQUEST,
                "VALIDATION_FAILED",
                expectedMessage
        );
        verifyNoInteractions(gradeService);
    }

    static Stream<Arguments> invalidSemesterParams() {
        return Stream.of(
                Arguments.of("학기가 빈 문자열이면 400", "", "학기를 입력해 주세요."),
                Arguments.of("학기가 공백만 있으면 400", "   ", "학기를 입력해 주세요."),
                Arguments.of("학기가 탭과 줄바꿈만 있으면 400", "\t\n", "학기를 입력해 주세요."),
                Arguments.of("학기가 21자이면 400", "가".repeat(21), "학기는 20자 이하로 입력해 주세요.")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("validSemesterBoundaryParams")
    void getSemesterSummary_whenSemesterQueryParamIsAtBoundary_returns200(
            String caseName,
            String semester
    ) throws Exception {
        SemesterGradeSummaryResponseDto response = summaryResponse(semester, 4.0, 15);
        given(gradeService.getSemesterSummary(semester))
                .willReturn(response);

        mockMvc.perform(get("/api/grades/summary").param("semester", semester))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.semester").value(semester));
    }

    static Stream<Arguments> validSemesterBoundaryParams() {
        return Stream.of(
                Arguments.of("학기 1자 경계값 통과", "1"),
                Arguments.of("학기 20자 경계값 통과", "가".repeat(20))
        );
    }

    @Test
    void getSemesterSummary_withValidSemester_returns200() throws Exception {
        SemesterGradeSummaryResponseDto response = summaryResponse("1학년 1학기", 4.5, 3);
        given(gradeService.getSemesterSummary("1학년 1학기"))
                .willReturn(response);

        mockMvc.perform(get("/api/grades/summary").param("semester", "1학년 1학기"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.semester").value("1학년 1학기"))
                .andExpect(jsonPath("$.totalGpa").value(4.5))
                .andExpect(jsonPath("$.totalEarnedCredits").value(3));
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
