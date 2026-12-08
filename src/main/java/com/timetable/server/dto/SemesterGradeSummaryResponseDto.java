package com.timetable.server.dto;

import lombok.Getter;

@Getter
public class SemesterGradeSummaryResponseDto {
    private String semester;
    private Double totalGpa;
    private Double totalEarnedCredits;

    public SemesterGradeSummaryResponseDto(String semester, double totalGpa, double totalEarnedCredits) {
        this.semester = semester;
        this.totalGpa = totalGpa;
        this.totalEarnedCredits = totalEarnedCredits;
    }
}
