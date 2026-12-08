package com.timetable.server.dto;

import com.timetable.server.entity.Schedule;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class ScheduleCreateRequestDto {
    @NotBlank(message = "일정 제목을 입력해 주세요.")
    @Size(max = 255, message = "일정 제목은 255자 이하로 입력해 주세요.")
    private String title;

    @Size(max = 500, message = "메모는 500자 이하로 입력해 주세요.")
    private String memo;

    // "2026-03-25T09:00:00"과 초 없는 "2026-03-25T09:00" 둘 다 읽힌다.
    @NotNull(message = "시작 시간을 입력해 주세요.")
    private LocalDateTime startTime;

    @NotNull(message = "종료 시간을 입력해 주세요.")
    private LocalDateTime endTime;

    // 시작과 끝이 같은 일정은 허용한다.
    @AssertTrue(message = "종료 시간은 시작 시간보다 빠를 수 없습니다.")
    public boolean isEndNotBeforeStart() {
        if (startTime == null || endTime == null) {
            return true;
        }
        return !endTime.isBefore(startTime);
    }

    public Schedule toEntity() {
        return new Schedule(title, memo, startTime, endTime);
    }
}
