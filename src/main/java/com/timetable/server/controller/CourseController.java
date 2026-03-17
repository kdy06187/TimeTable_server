package com.timetable.server.controller;

import com.timetable.server.dto.CourseCreateRequestDto;
import com.timetable.server.dto.CourseGradeUpdateRequestDto;
import com.timetable.server.dto.CourseResponseDto;
import com.timetable.server.entity.Course;
import com.timetable.server.service.CourseService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {
    private final CourseService courseService;

    @PostMapping
    public ResponseEntity<CourseResponseDto> createCourse(@RequestBody CourseCreateRequestDto requestDto){
        Course savedCourse = courseService.createCourse(requestDto);
        CourseResponseDto responseDto = new CourseResponseDto(savedCourse);

        return ResponseEntity.status(HttpStatus.CREATED).body(responseDto);
    }
    @PatchMapping("/{id}")
    public ResponseEntity<CourseResponseDto> updateCourse(@PathVariable Long id,@RequestBody CourseCreateRequestDto requestDto){
        Course updatedCourse = courseService.updateCourse(id,requestDto);
        CourseResponseDto responseDto = new CourseResponseDto(updatedCourse);

        return ResponseEntity.status(HttpStatus.CREATED).body(responseDto);
    }
    @GetMapping
    public ResponseEntity<List<CourseResponseDto>> getAllCourses(){
        List<CourseResponseDto> response = courseService.getAllCourses();
        return ResponseEntity.ok(response);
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
