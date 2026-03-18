package com.timetable.server.dto;

import lombok.Getter;

@Getter
public class CourseGradeUpdateRequestDto {
    private String letterGrade;
    private Integer credit;
    private Boolean isMajor;

}
