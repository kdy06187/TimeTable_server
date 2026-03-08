package com.timetable.server.controller;

import com.timetable.server.dto.SemesterGradeSummaryResponseDto;
import com.timetable.server.entity.SemesterGradeSummary;
import com.timetable.server.service.CourseService;
import com.timetable.server.service.GradeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/grades")
@RequiredArgsConstructor
public class GradeController {
    private final GradeService gradeService;

    @GetMapping("/{semester}/summary")
    public ResponseEntity<SemesterGradeSummaryResponseDto> getSemesterSummary(@PathVariable String semester){
        SemesterGradeSummaryResponseDto dto = gradeService.getSemesterSummary(semester);
        return ResponseEntity.ok(dto);
    }
}
