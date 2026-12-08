package com.timetable.server.controller;

import com.timetable.server.dto.ScheduleCreateRequestDto;
import com.timetable.server.dto.ScheduleResponseDto;
import com.timetable.server.entity.Schedule;
import com.timetable.server.exception.ApiException;
import com.timetable.server.exception.ErrorCode;
import com.timetable.server.service.ScheduleService;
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
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ScheduleController.class)
@ActiveProfiles("test")
class ScheduleControllerTest {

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

    @Test
    void createSchedule_returns201AndIncludesZeroSecondsInTimeStrings() throws Exception {
        ScheduleResponseDto response = sampleScheduleResponse(
                1L,
                "동아리 회의",
                "학생회관 201",
                LocalDateTime.of(2026, 3, 25, 9, 0, 0),
                LocalDateTime.of(2026, 3, 25, 10, 0, 0)
        );
        given(scheduleService.createSchedule(any(ScheduleCreateRequestDto.class)))
                .willReturn(response);

        mockMvc.perform(post("/api/schedules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_SCHEDULE_JSON))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("동아리 회의"))
                .andExpect(jsonPath("$.startTime").value("2026-03-25T09:00:00"))
                .andExpect(jsonPath("$.endTime").value("2026-03-25T10:00:00"));
    }

    @Test
    void getAllSchedules_returns200AndFormatsBoundaryAndNonZeroSecondTimes() throws Exception {
        List<ScheduleResponseDto> responses = List.of(
                sampleScheduleResponse(
                        1L,
                        "자정 일정",
                        null,
                        LocalDateTime.of(2026, 3, 25, 0, 0, 0),
                        LocalDateTime.of(2026, 3, 25, 23, 59, 59)
                ),
                sampleScheduleResponse(
                        2L,
                        "발표",
                        "강의실",
                        LocalDateTime.of(2026, 3, 26, 14, 30, 45),
                        LocalDateTime.of(2026, 3, 26, 15, 0, 0)
                )
        );
        given(scheduleService.getAllSchedules())
                .willReturn(responses);

        mockMvc.perform(get("/api/schedules"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].startTime").value("2026-03-25T00:00:00"))
                .andExpect(jsonPath("$[0].endTime").value("2026-03-25T23:59:59"))
                .andExpect(jsonPath("$[1].startTime").value("2026-03-26T14:30:45"))
                .andExpect(jsonPath("$[1].endTime").value("2026-03-26T15:00:00"));
    }

    @Test
    void getAllSchedules_whenEmpty_returns200AndEmptyArray() throws Exception {
        given(scheduleService.getAllSchedules()).willReturn(List.of());

        mockMvc.perform(get("/api/schedules"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void updateSchedule_returns200AndUpdatedScheduleBodyWithSeconds() throws Exception {
        ScheduleResponseDto response = sampleScheduleResponse(
                1L,
                "변경된 회의",
                "온라인",
                LocalDateTime.of(2026, 3, 25, 11, 0, 0),
                LocalDateTime.of(2026, 3, 25, 12, 30, 0)
        );
        given(scheduleService.updateSchedule(eq(1L), any(ScheduleCreateRequestDto.class)))
                .willReturn(response);

        mockMvc.perform(patch("/api/schedules/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_SCHEDULE_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("변경된 회의"))
                .andExpect(jsonPath("$.startTime").value("2026-03-25T11:00:00"))
                .andExpect(jsonPath("$.endTime").value("2026-03-25T12:30:00"));
    }

    @Test
    void deleteSchedule_returns204WithEmptyBody() throws Exception {
        willDoNothing().given(scheduleService).deleteSchedule(1L);

        mockMvc.perform(delete("/api/schedules/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }

    @Test
    void updateSchedule_whenScheduleNotFound_returns404WithScheduleNotFoundError() throws Exception {
        given(scheduleService.updateSchedule(eq(999L), any(ScheduleCreateRequestDto.class)))
                .willThrow(new ApiException(ErrorCode.SCHEDULE_NOT_FOUND));

        expectError(
                mockMvc.perform(patch("/api/schedules/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_SCHEDULE_JSON)),
                HttpStatus.NOT_FOUND,
                "SCHEDULE_NOT_FOUND",
                "일정을 찾을 수 없습니다."
        );
    }

    @Test
    void deleteSchedule_whenScheduleNotFound_returns404WithScheduleNotFoundError() throws Exception {
        willThrow(new ApiException(ErrorCode.SCHEDULE_NOT_FOUND))
                .given(scheduleService).deleteSchedule(999L);

        expectError(
                mockMvc.perform(delete("/api/schedules/999")),
                HttpStatus.NOT_FOUND,
                "SCHEDULE_NOT_FOUND",
                "일정을 찾을 수 없습니다."
        );
    }

    @Test
    void createSchedule_whenJsonIsMalformed_returns400InvalidRequest() throws Exception {
        expectError(
                mockMvc.perform(post("/api/schedules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"title\": \"동아리\"")),
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "요청 형식이 올바르지 않습니다."
        );
    }

    @Test
    void createSchedule_whenDateTimeFormatIsInvalid_returns400InvalidRequest() throws Exception {
        String invalidDateJson = """
                {
                  "title": "동아리 회의",
                  "memo": "메모",
                  "startTime": "2026-99-99T09:00:00",
                  "endTime": "2026-03-25T10:00:00"
                }
                """;

        expectError(
                mockMvc.perform(post("/api/schedules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidDateJson)),
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "요청 형식이 올바르지 않습니다."
        );
    }

    @Test
    void updateSchedule_whenIdIsNotNumeric_returns400InvalidRequest() throws Exception {
        expectError(
                mockMvc.perform(patch("/api/schedules/abc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_SCHEDULE_JSON)),
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "요청 형식이 올바르지 않습니다."
        );
    }

    @Test
    void deleteSchedule_whenIdIsNotNumeric_returns400InvalidRequest() throws Exception {
        expectError(
                mockMvc.perform(delete("/api/schedules/abc")),
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "요청 형식이 올바르지 않습니다."
        );
    }

    @Test
    void createSchedule_whenContentTypeIsNotJson_returns415UnsupportedMediaType() throws Exception {
        expectError(
                mockMvc.perform(post("/api/schedules")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("not json")),
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "UNSUPPORTED_MEDIA_TYPE",
                "요청 형식은 JSON이어야 합니다."
        );
    }

    @Test
    void createSchedule_whenServiceThrowsRuntimeException_returns500WithoutInternalDetails() throws Exception {
        given(scheduleService.createSchedule(any(ScheduleCreateRequestDto.class)))
                .willThrow(new RuntimeException("Unexpected SQL insert failure in ScheduleService"));

        MvcResult result = expectError(
                mockMvc.perform(post("/api/schedules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_SCHEDULE_JSON)),
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_ERROR",
                "서버에 문제가 생겼습니다. 잠시 후 다시 시도해 주세요."
        ).andReturn();

        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(body).doesNotContain(
                "RuntimeException",
                "Exception",
                "ScheduleService",
                "java.",
                "at com.",
                "SQL"
        );
    }

    @Test
    void getScheduleById_returns405MethodNotAllowed() throws Exception {
        expectError(
                mockMvc.perform(get("/api/schedules/1")),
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

    private ScheduleResponseDto sampleScheduleResponse(
            Long id,
            String title,
            String memo,
            LocalDateTime startTime,
            LocalDateTime endTime
    ) {
        Schedule schedule = mock(Schedule.class);
        given(schedule.getId()).willReturn(id);
        given(schedule.getTitle()).willReturn(title);
        given(schedule.getMemo()).willReturn(memo);
        given(schedule.getStartTime()).willReturn(startTime);
        given(schedule.getEndTime()).willReturn(endTime);
        return new ScheduleResponseDto(schedule);
    }
}
