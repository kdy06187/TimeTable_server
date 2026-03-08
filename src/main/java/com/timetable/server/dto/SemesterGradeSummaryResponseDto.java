package com.timetable.server.dto;

import com.timetable.server.entity.SemesterGradeSummary;
import lombok.Getter;

@Getter
public class SemesterGradeSummaryResponseDto {
    private String semester;
    private Double totalGpa;
    private Integer totalEarnedCredits;

    public SemesterGradeSummaryResponseDto(SemesterGradeSummary summary) {
        this.semester = summary.getSemester();
        this.totalGpa = summary.getTotalGpa();
        this.totalEarnedCredits = summary.getTotalEarnedCredits();
    }
}
