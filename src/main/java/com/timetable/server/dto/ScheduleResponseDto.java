package com.timetable.server.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.timetable.server.entity.Schedule;
import lombok.Getter;

import java.time.LocalDateTime;
@Getter
public class ScheduleResponseDto {
    private Long id;
    private String title;
    private String memo;

    // 초가 0이어도 잘리지 않게 형식을 고정한다(기본 직렬화는 "09:00"처럼 초를 생략한다).
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime startTime;
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime endTime;

    public ScheduleResponseDto(Schedule schedule){
        this.id = schedule.getId();
        this.title = schedule.getTitle();;
        this.memo = schedule.getMemo();
        this.startTime = schedule.getStartTime();
        this.endTime = schedule.getEndTime();
    }
}
