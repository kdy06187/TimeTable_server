package com.timetable.server.dto;

import com.timetable.server.entity.Schedule;
import lombok.Getter;

import java.time.LocalDateTime;
@Getter
public class ScheduleResponseDto {
    private Long id;
    private String title;
    private String memo;

    // 🌟 프론트에서 "2026-03-25T09:00:00"로 보내면 알아서 파싱됩니다!
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    public ScheduleResponseDto(Schedule schedule){
        this.id = schedule.getId();
        this.title = schedule.getTitle();;
        this.memo = schedule.getMemo();
        this.startTime = schedule.getStartTime();
        this.endTime = schedule.getEndTime();
    }
}
