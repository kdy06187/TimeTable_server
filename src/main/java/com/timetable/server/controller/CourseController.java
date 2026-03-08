package com.timetable.server.controller;

import com.timetable.server.dto.CourseCreateRequestDto;
import com.timetable.server.dto.CourseGradeUpdateRequestDto;
import com.timetable.server.dto.CourseResponseDto;
import com.timetable.server.service.CourseService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {
    private final CourseService courseService;

    @PostMapping
    public ResponseEntity<String> createCourse(@RequestBody CourseCreateRequestDto requestDto){
        Long savedCourseId = courseService.createCourse(requestDto);

        return ResponseEntity.ok("✅ 과목 생성 완료! DB 저장 ID: "+savedCourseId);
    }
    @GetMapping("/{semester}")
    public ResponseEntity<List<CourseResponseDto>> getCourses(@PathVariable String semester){
        List<CourseResponseDto> response = courseService.getCourseBySemester(semester);

        return ResponseEntity.ok(response);
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteCourse(@PathVariable Long id){
        courseService.deleteCourse(id);
        return ResponseEntity.ok("과목 삭제 완료");
    }
    @PatchMapping("/{id}/grade")
    public ResponseEntity<String> updateCourseGrade(
            @PathVariable Long id,
            @RequestBody CourseGradeUpdateRequestDto requestDto){
        courseService.updateGrade(id,requestDto.getLetterGrade());
        return ResponseEntity.ok("성적 갱신 완료");
    }
}
