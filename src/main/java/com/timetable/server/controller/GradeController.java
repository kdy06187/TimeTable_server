package com.timetable.server.controller;

import com.timetable.server.dto.SemesterGradeSummaryResponseDto;
import com.timetable.server.service.GradeService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// 파라미터의 @NotBlank·@Size는 Spring MVC가 메서드 실행 전에 직접 검사한다.
// 클래스에 @Validated를 붙이면 이 검사 대신 AOP 검사로 바뀌어 다른 예외가 나므로 붙이지 않는다.
@RestController
@RequestMapping("/api/grades")
@RequiredArgsConstructor
public class GradeController {
    private final GradeService gradeService;

    @GetMapping("/summary")
    public ResponseEntity<SemesterGradeSummaryResponseDto> getSemesterSummary(
            @RequestParam
            @NotBlank(message = "학기를 입력해 주세요.")
            @Size(max = 20, message = "학기는 20자 이하로 입력해 주세요.")
            String semester){
        return ResponseEntity.ok(gradeService.getSemesterSummary(semester));
    }
}
