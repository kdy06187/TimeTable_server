package com.timetable.server.dto;

import lombok.Getter;

import java.time.LocalTime;
import java.util.List;

@Getter
public class CourseCreateRequestDto {
    private String semester;
    private String title;
    private String professor;
    private String room;
    private Integer credit;
    private Boolean isMajor;
    private Boolean isOnline;

    private List<TimeDto> times;

    @Getter
    public static class TimeDto{
        private Integer dayOfWeek;
        private Integer timeStart;
        private Integer timeEnd;
    }
}
