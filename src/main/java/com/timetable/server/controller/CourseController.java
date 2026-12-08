package com.timetable.server.controller;

import com.timetable.server.dto.CourseCreateRequestDto;
import com.timetable.server.dto.CourseGradeUpdateRequestDto;
import com.timetable.server.dto.CourseResponseDto;
import com.timetable.server.dto.CourseUpdateRequestDto;
import com.timetable.server.service.CourseService;
import jakarta.validation.Valid;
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
    public ResponseEntity<CourseResponseDto> createCourse(@Valid @RequestBody CourseCreateRequestDto requestDto){
        return ResponseEntity.status(HttpStatus.CREATED).body(courseService.createCourse(requestDto));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<CourseResponseDto> updateCourse(@PathVariable Long id, @Valid @RequestBody CourseUpdateRequestDto requestDto){
        return ResponseEntity.ok(courseService.updateCourse(id, requestDto));
    }

    @GetMapping
    public ResponseEntity<List<CourseResponseDto>> getAllCourses(){
        return ResponseEntity.ok(courseService.getAllCourses());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCourse(@PathVariable Long id){
        courseService.deleteCourse(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/grade")
    public ResponseEntity<CourseResponseDto> updateCourseGrade(
            @PathVariable Long id,
            @Valid @RequestBody CourseGradeUpdateRequestDto requestDto){
        return ResponseEntity.ok(courseService.updateGrade(id, requestDto));
    }
}
