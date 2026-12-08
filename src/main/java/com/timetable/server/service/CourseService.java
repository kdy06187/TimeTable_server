package com.timetable.server.service;

import com.timetable.server.dto.CourseCreateRequestDto;
import com.timetable.server.dto.CourseCreateRequestDto.TimeDto;
import com.timetable.server.dto.CourseGradeUpdateRequestDto;
import com.timetable.server.dto.CourseResponseDto;
import com.timetable.server.dto.CourseUpdateRequestDto;
import com.timetable.server.entity.Course;
import com.timetable.server.entity.CourseTime;
import com.timetable.server.entity.Grade;
import com.timetable.server.entity.SemesterGradeSummary;
import com.timetable.server.exception.ApiException;
import com.timetable.server.exception.ErrorCode;
import com.timetable.server.repository.CourseRepository;
import com.timetable.server.repository.SemesterGradeSummaryRepository;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CourseService {
    private final CourseRepository courseRepository;
    private final SemesterGradeSummaryRepository semesterGradeSummaryRepository;

    @Transactional
    public CourseResponseDto createCourse(CourseCreateRequestDto dto){
        Course saveCourse = courseRepository.save(new Course(dto));

        calculateAndSaveSemesterSummary(saveCourse.getSemester());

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

        calculateAndSaveSemesterSummary(course.getSemester());
    }

    @Transactional
    public CourseResponseDto updateGrade(Long courseId, CourseGradeUpdateRequestDto requestDto){
        Grade grade = toGrade(requestDto.getLetterGrade());
        Course course = loadCourse(courseId);

        course.setGrade(grade);
        course.setCredit(requestDto.getCredit());
        course.setIsMajor(requestDto.getIsMajor());

        calculateAndSaveSemesterSummary(course.getSemester());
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

    // 예전 데이터에는 학점이 비어 있는 과목이 있을 수 있어 0학점으로 계산한다.
    private static int creditOf(Course course){
        return course.getCredit() == null ? 0 : course.getCredit();
    }

    private void calculateAndSaveSemesterSummary(String semester){
        List<Course> courses = courseRepository.findBySemesterAndIsDeletedFalse(semester);

        double totalScore = 0.0;
        int gpaCredits = 0;
        int totalEarnedCredits = 0;

        for(Course c : courses){
            Grade grade = c.getGrade();
            // 미입력(null) 과목은 평점·취득 학점 모두에서 뺀다.
            if (grade == null || grade == Grade.NON_PASS) continue;

            int credit = creditOf(c);
            totalEarnedCredits += credit;
            if(grade.isCountedInGpa()){
                gpaCredits += credit;
                totalScore += (grade.getScore() * credit);
            }
        }

        double semesterGpa = (gpaCredits == 0) ? 0.0 : (totalScore/gpaCredits);
        semesterGpa = Math.round(semesterGpa * 100.0)/100.0;

        SemesterGradeSummary summary = semesterGradeSummaryRepository.findBySemester(semester)
                .orElse(new SemesterGradeSummary(semester));
        summary.setTotalGpa(semesterGpa);
        summary.setTotalEarnedCredits(totalEarnedCredits);

        semesterGradeSummaryRepository.save(summary);
    }
}
