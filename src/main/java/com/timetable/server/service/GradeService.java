package com.timetable.server.service;

import com.timetable.server.dto.SemesterGradeSummaryResponseDto;
import com.timetable.server.entity.SemesterGradeSummary;
import com.timetable.server.repository.SemesterGradeSummaryRepository;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GradeService {
    private final SemesterGradeSummaryRepository semesterGradeSummaryRepository;

    @Transactional(readOnly = true)
    public SemesterGradeSummaryResponseDto getSemesterSummary(String semester){
        SemesterGradeSummary summary = semesterGradeSummaryRepository.findBySemester(semester)
                .orElse(new SemesterGradeSummary(semester));
        return new SemesterGradeSummaryResponseDto(summary);
    }
}
