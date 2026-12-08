package com.timetable.server.service;

import com.timetable.server.dto.SemesterGradeSummaryResponseDto;
import com.timetable.server.repository.CourseRepository;
import com.timetable.server.service.GradeSummaryCalculator.SummaryResult;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GradeService {
    private final CourseRepository courseRepository;

    // 저장해 두지 않고 요청할 때마다 그 학기의 현재 과목으로 계산한다. 그래서 수정 직후에도 항상 최신 값이다.
    @Transactional(readOnly = true)
    public SemesterGradeSummaryResponseDto summary(String semester){
        SummaryResult result = GradeSummaryCalculator.calculate(
                courseRepository.findBySemesterAndIsDeletedFalse(semester));
        return new SemesterGradeSummaryResponseDto(semester, result.gpa(), result.earnedCredits());
    }
}
