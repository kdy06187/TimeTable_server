package com.timetable.server.controller;

import com.timetable.server.dto.SemesterGradeSummaryResponseDto;
import com.timetable.server.service.GradeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/grades")
@RequiredArgsConstructor
public class GradeController {
    private final GradeService gradeService;

    @GetMapping("/summary")
    public ResponseEntity<SemesterGradeSummaryResponseDto> getSemesterSummary(@RequestParam String semester){
        return ResponseEntity.ok(gradeService.getSemesterSummary(semester));
    }
}
