package com.timetable.server.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.timetable.server.dto.ScheduleCreateRequestDto;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor
public class Schedule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;
    @Column(length = 500)
    private String memo;

    @Column(nullable = false)

    private LocalDateTime startTime;
    @Column(nullable = false)

    private LocalDateTime endTime;

    public Schedule(String title, String memo, LocalDateTime startTime, LocalDateTime endTime) {
        this.title = title;
        this.memo = memo;
        this.startTime = startTime;
        this.endTime = endTime;
    }
    public void setSchedule(ScheduleCreateRequestDto dto){
        this.title = dto.getTitle();
        this.memo = dto.getMemo();
        this.startTime = dto.getStartTime();
        this.endTime = dto.getEndTime();
    }

}
