package com.timetable.server.controller;

import com.timetable.server.dto.ScheduleCreateRequestDto;
import com.timetable.server.dto.ScheduleResponseDto;
import com.timetable.server.entity.Schedule;
import com.timetable.server.service.ScheduleService;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ScheduleController.class)
@ActiveProfiles("test")
class ScheduleValidationTest {

    private static final String VALID_SCHEDULE_JSON = """
            {
              "title": "동아리 회의",
              "memo": "학생회관 201",
              "startTime": "2026-03-25T09:00:00",
              "endTime": "2026-03-25T10:00:00"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ScheduleService scheduleService;

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidScheduleCases")
    void createSchedule_whenRequestIsInvalid_returns400ValidationFailed(
            String caseName,
            String requestBody,
            String expectedMessage
    ) throws Exception {
        expectError(
                mockMvc.perform(post("/api/schedules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)),
                HttpStatus.BAD_REQUEST,
                "VALIDATION_FAILED",
                expectedMessage
        );
        verifyNoInteractions(scheduleService);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidScheduleCases")
    void updateSchedule_whenRequestIsInvalid_returns400ValidationFailed(
            String caseName,
            String requestBody,
            String expectedMessage
    ) throws Exception {
        expectError(
                mockMvc.perform(patch("/api/schedules/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)),
                HttpStatus.BAD_REQUEST,
                "VALIDATION_FAILED",
                expectedMessage
        );
        verifyNoInteractions(scheduleService);
    }

    static Stream<Arguments> invalidScheduleCases() {
        return Stream.of(
                Arguments.of(
                        "일정 제목이 누락되면 400",
                        """
                        { "startTime": "2026-03-25T09:00:00", "endTime": "2026-03-25T10:00:00" }
                        """,
                        "일정 제목을 입력해 주세요."
                ),
                Arguments.of(
                        "일정 제목이 null이면 400",
                        """
                        { "title": null, "startTime": "2026-03-25T09:00:00", "endTime": "2026-03-25T10:00:00" }
                        """,
                        "일정 제목을 입력해 주세요."
                ),
                Arguments.of(
                        "일정 제목이 빈 문자열이면 400",
                        """
                        { "title": "", "startTime": "2026-03-25T09:00:00", "endTime": "2026-03-25T10:00:00" }
                        """,
                        "일정 제목을 입력해 주세요."
                ),
                Arguments.of(
                        "일정 제목이 공백만 있으면 400",
                        """
                        { "title": "   ", "startTime": "2026-03-25T09:00:00", "endTime": "2026-03-25T10:00:00" }
                        """,
                        "일정 제목을 입력해 주세요."
                ),
                Arguments.of(
                        "일정 제목이 256자이면 400",
                        "{\"title\":\"" + "가".repeat(256)
                                + "\",\"startTime\":\"2026-03-25T09:00:00\",\"endTime\":\"2026-03-25T10:00:00\"}",
                        "일정 제목은 255자 이하로 입력해 주세요."
                ),
                Arguments.of(
                        "메모가 501자이면 400",
                        "{\"title\":\"동아리 회의\",\"memo\":\"" + "가".repeat(501)
                                + "\",\"startTime\":\"2026-03-25T09:00:00\",\"endTime\":\"2026-03-25T10:00:00\"}",
                        "메모는 500자 이하로 입력해 주세요."
                ),
                Arguments.of(
                        "시작 시간이 누락되면 400",
                        """
                        { "title": "동아리 회의", "endTime": "2026-03-25T10:00:00" }
                        """,
                        "시작 시간을 입력해 주세요."
                ),
                Arguments.of(
                        "시작 시간이 null이면 400",
                        """
                        { "title": "동아리 회의", "startTime": null, "endTime": "2026-03-25T10:00:00" }
                        """,
                        "시작 시간을 입력해 주세요."
                ),
                Arguments.of(
                        "종료 시간이 누락되면 400",
                        """
                        { "title": "동아리 회의", "startTime": "2026-03-25T09:00:00" }
                        """,
                        "종료 시간을 입력해 주세요."
                ),
                Arguments.of(
                        "종료 시간이 null이면 400",
                        """
                        { "title": "동아리 회의", "startTime": "2026-03-25T09:00:00", "endTime": null }
                        """,
                        "종료 시간을 입력해 주세요."
                ),
                Arguments.of(
                        "종료 시간이 시작 시간보다 1초 빠르면 400",
                        """
                        {
                          "title": "동아리 회의",
                          "startTime": "2026-03-25T10:00:00",
                          "endTime": "2026-03-25T09:59:59"
                        }
                        """,
                        "종료 시간은 시작 시간보다 빠를 수 없습니다."
                ),
                Arguments.of(
                        "초 없는 형식에서 종료 시간이 시작 시간보다 빠르면 400",
                        """
                        {
                          "title": "동아리 회의",
                          "startTime": "2026-03-25T10:00",
                          "endTime": "2026-03-25T09:00"
                        }
                        """,
                        "종료 시간은 시작 시간보다 빠를 수 없습니다."
                )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("validScheduleBoundaryCases")
    void createSchedule_whenBoundaryOrOptionalFieldsAreValid_returns201(
            String caseName,
            String requestBody
    ) throws Exception {
        ScheduleResponseDto response = sampleScheduleResponse(1L, "동아리 회의");
        given(scheduleService.createSchedule(any(ScheduleCreateRequestDto.class)))
                .willReturn(response);

        mockMvc.perform(post("/api/schedules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("validScheduleBoundaryCases")
    void updateSchedule_whenBoundaryOrOptionalFieldsAreValid_returns200(
            String caseName,
            String requestBody
    ) throws Exception {
        ScheduleResponseDto response = sampleScheduleResponse(1L, "동아리 회의");
        given(scheduleService.updateSchedule(eq(1L), any(ScheduleCreateRequestDto.class)))
                .willReturn(response);

        mockMvc.perform(patch("/api/schedules/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    static Stream<Arguments> validScheduleBoundaryCases() {
        return Stream.of(
                Arguments.of(
                        "일정 제목 255자 경계값 통과",
                        "{\"title\":\"" + "가".repeat(255)
                                + "\",\"startTime\":\"2026-03-25T09:00:00\",\"endTime\":\"2026-03-25T10:00:00\"}"
                ),
                Arguments.of(
                        "메모 500자 경계값 통과",
                        "{\"title\":\"동아리 회의\",\"memo\":\"" + "가".repeat(500)
                                + "\",\"startTime\":\"2026-03-25T09:00:00\",\"endTime\":\"2026-03-25T10:00:00\"}"
                ),
                Arguments.of(
                        "메모 생략 통과",
                        """
                        { "title": "동아리 회의", "startTime": "2026-03-25T09:00:00", "endTime": "2026-03-25T10:00:00" }
                        """
                ),
                Arguments.of(
                        "메모 null 통과",
                        """
                        {
                          "title": "동아리 회의",
                          "memo": null,
                          "startTime": "2026-03-25T09:00:00",
                          "endTime": "2026-03-25T10:00:00"
                        }
                        """
                ),
                Arguments.of(
                        "초 없는 시간 형식 통과",
                        """
                        { "title": "동아리 회의", "startTime": "2026-03-25T09:00", "endTime": "2026-03-25T10:00" }
                        """
                ),
                Arguments.of(
                        "종료 시간과 시작 시간이 같으면 통과",
                        """
                        { "title": "동아리 회의", "startTime": "2026-03-25T09:00:00", "endTime": "2026-03-25T09:00:00" }
                        """
                )
        );
    }

    @Test
    void createSchedule_whenMultipleFieldsFailValidation_returnsFirstMessageByAlphabeticalFieldName() throws Exception {
        // 위반 필드: endTime, startTime, title -> 알파벳순 첫 번째인 endTime 메시지 하나만 반환한다.
        String multipleInvalidJson = """
                {
                  "title": "",
                  "startTime": null,
                  "endTime": null
                }
                """;

        expectError(
                mockMvc.perform(post("/api/schedules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(multipleInvalidJson)),
                HttpStatus.BAD_REQUEST,
                "VALIDATION_FAILED",
                "종료 시간을 입력해 주세요."
        );
        verifyNoInteractions(scheduleService);
    }

    @Test
    void createSchedule_withValidRequest_returns201() throws Exception {
        ScheduleResponseDto response = sampleScheduleResponse(1L, "동아리 회의");
        given(scheduleService.createSchedule(any(ScheduleCreateRequestDto.class)))
                .willReturn(response);

        mockMvc.perform(post("/api/schedules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_SCHEDULE_JSON))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void getAllSchedules_withValidRequest_returns200() throws Exception {
        List<ScheduleResponseDto> responses = List.of(sampleScheduleResponse(1L, "동아리 회의"));
        given(scheduleService.getAllSchedules())
                .willReturn(responses);

        mockMvc.perform(get("/api/schedules"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void updateSchedule_withValidRequest_returns200() throws Exception {
        ScheduleResponseDto response = sampleScheduleResponse(1L, "동아리 회의");
        given(scheduleService.updateSchedule(eq(1L), any(ScheduleCreateRequestDto.class)))
                .willReturn(response);

        mockMvc.perform(patch("/api/schedules/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_SCHEDULE_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void deleteSchedule_withValidRequest_returns204() throws Exception {
        willDoNothing().given(scheduleService).deleteSchedule(1L);

        mockMvc.perform(delete("/api/schedules/1"))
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

    private ScheduleResponseDto sampleScheduleResponse(Long id, String title) {
        Schedule schedule = mock(Schedule.class);
        given(schedule.getId()).willReturn(id);
        given(schedule.getTitle()).willReturn(title);
        given(schedule.getMemo()).willReturn("학생회관 201");
        given(schedule.getStartTime()).willReturn(LocalDateTime.of(2026, 3, 25, 9, 0, 0));
        given(schedule.getEndTime()).willReturn(LocalDateTime.of(2026, 3, 25, 10, 0, 0));
        return new ScheduleResponseDto(schedule);
    }
}
