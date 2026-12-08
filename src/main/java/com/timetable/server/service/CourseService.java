package com.timetable.server.service;

import com.timetable.server.dto.CourseCreateRequestDto;
import com.timetable.server.dto.CourseCreateRequestDto.TimeDto;
import com.timetable.server.dto.CourseGradeUpdateRequestDto;
import com.timetable.server.dto.CourseResponseDto;
import com.timetable.server.dto.CourseUpdateRequestDto;
import com.timetable.server.entity.Course;
import com.timetable.server.entity.CourseTime;
import com.timetable.server.entity.Grade;
import com.timetable.server.exception.ApiException;
import com.timetable.server.exception.ErrorCode;
import com.timetable.server.repository.CourseRepository;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CourseService {
    private final CourseRepository courseRepository;

    @Transactional
    public CourseResponseDto createCourse(CourseCreateRequestDto dto){
        Course saveCourse = courseRepository.save(new Course(dto));
        return new CourseResponseDto(saveCourse);
    }

    @Transactional
    public CourseResponseDto updateCourse(Long id, CourseUpdateRequestDto dto){
        Course course = loadCourse(id);
        if(dto.getSemester() != null) course.setSemester(dto.getSemester());
        if(dto.getTitle() != null) course.setTitle(dto.getTitle());
        if(dto.getRoom() != null) course.setRoom(dto.getRoom());
        if(dto.getProfessor() != null) course.setProfessor(dto.getProfessor());
        if(dto.getIsOnline() != null)  course.setIsOnline(dto.getIsOnline());
        if(dto.getCredit() != null) course.setCredit(dto.getCredit());
        if(dto.getTimes() != null){
            course.getCourseTimes().clear();
            for(TimeDto timedto : dto.getTimes()){
                CourseTime newTime = new CourseTime(timedto.getDayOfWeek(),timedto.getTimeStart(),timedto.getTimeEnd());
                newTime.setCourse(course);
                course.getCourseTimes().add(newTime);
            }
        }
        return new CourseResponseDto(course);
    }

    @Transactional(readOnly = true)
    public List<CourseResponseDto> getAllCourses(){
        return courseRepository.findAllByIsDeletedFalse().stream()
                .map(CourseResponseDto::new)
                .toList();
    }

    @Transactional
    public void deleteCourse(Long id){
        Course course = loadCourse(id);
        // 실제로 지우지 않고 표시만 한다. 트랜잭션이 끝날 때 UPDATE가 나간다.
        course.setIsDeleted(true);
    }

    @Transactional
    public CourseResponseDto updateGrade(Long courseId, CourseGradeUpdateRequestDto requestDto){
        Grade grade = toGrade(requestDto.getLetterGrade());
        Course course = loadCourse(courseId);

        course.setGrade(grade);
        course.setCredit(requestDto.getCredit());
        course.setIsMajor(requestDto.getIsMajor());
        return new CourseResponseDto(course);
    }

    // 한 건 조회는 이 메서드 한 곳에서만 한다. 삭제된 과목은 없는 것으로 본다.
    private Course loadCourse(Long id){
        return courseRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ApiException(ErrorCode.COURSE_NOT_FOUND));
    }

    // 성적 값이 없으면(null) 미입력으로 저장한다. 입력했던 성적을 되돌릴 때도 이 경로다.
    private Grade toGrade(String letterGrade){
        if (letterGrade == null) {
            return null;
        }
        try {
            return Grade.fromLetter(letterGrade);
        } catch (IllegalArgumentException unknownLetter) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }
    }
}
