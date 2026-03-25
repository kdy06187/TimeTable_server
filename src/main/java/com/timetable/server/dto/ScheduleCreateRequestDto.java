package com.timetable.server.dto;

import com.timetable.server.entity.Schedule;
import lombok.Getter;

import java.time.LocalDateTime;
@Getter
public class ScheduleCreateRequestDto {
    private String title;
    private String memo;

    // 🌟 프론트에서 "2026-03-25T09:00:00"로 보내면 알아서 파싱됩니다!
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    // DTO를 Entity로 변환하는 헬퍼 메서드
    public Schedule toEntity() {
        return new Schedule(title, memo, startTime, endTime);
    }
}
