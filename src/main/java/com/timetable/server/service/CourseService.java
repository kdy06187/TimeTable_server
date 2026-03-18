package com.timetable.server.service;

import com.timetable.server.dto.CourseCreateRequestDto;
import com.timetable.server.dto.CourseCreateRequestDto.TimeDto;
import com.timetable.server.dto.CourseGradeUpdateRequestDto;
import com.timetable.server.dto.CourseResponseDto;
import com.timetable.server.entity.Course;
import com.timetable.server.entity.CourseTime;
import com.timetable.server.entity.Grade;
import com.timetable.server.entity.SemesterGradeSummary;
import com.timetable.server.repository.CourseRepository;
import com.timetable.server.repository.SemesterGradeSummaryRepository;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CourseService {
    private final CourseRepository courseRepository;
    private final SemesterGradeSummaryRepository semesterGradeSummaryRepository;

    @Transactional
    public Course createCourse(CourseCreateRequestDto dto){
        Course course = new Course(dto);
        Course saveCourse = courseRepository.save(course);

        calculateAndSaveSemesterSummary(saveCourse.getSemester());

        return saveCourse;
    }
    @Transactional
    public Course updateCourse(Long id, CourseCreateRequestDto dto){
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("해당 과목을 찾을 수 없습니다."));
        if(dto.getTitle() != null) course.setTitle(dto.getTitle());
        if(dto.getRoom() != null) course.setRoom(dto.getRoom());
        if(dto.getProfessor() != null) course.setProfessor(dto.getProfessor());
        if(dto.getIsOnline() != null)  course.setIsOnline(dto.getIsOnline());
        if(dto.getTimes() != null){
            course.getCourseTimes().clear();
            for(TimeDto timedto : dto.getTimes()){
                CourseTime newTime = new CourseTime(timedto.getDayOfWeek(),timedto.getTimeStart(),timedto.getTimeEnd());
                newTime.setCourse(course);
                course.getCourseTimes().add(newTime);
            }
        }
        return course;

    }
    @Transactional(readOnly = true)
    public List<CourseResponseDto> getCourseBySemester(String semester){
        List<Course> courses = courseRepository.findBySemesterAndIsDeletedFalse(semester);

        return courses.stream()
                .map(CourseResponseDto::new)
                .collect(Collectors.toList());
    }
    @Transactional(readOnly = true)
    public List<CourseResponseDto> getAllCourses(){
        List<Course> courses = courseRepository.findAll();

        return courses.stream()
                .map(CourseResponseDto::new)
                .collect(Collectors.toList());
    }
    @Transactional
    public void deleteCourse(Long id){
        // 1. 안전하게 꺼내기 (만약 DB에 없는 ID면 예외를 튕겨냄)
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않거나 이미 삭제된 과목이야!"));

        // 2. 소프트 딜리트 처리 (이 한 줄로 나중에 UPDATE 쿼리가 자동 실행됨)
        course.setIsDeleted(true);

        // 3. 🚨 잊지 말자! 이 과목이 지워졌으니 해당 학기의 평균을 다시 계산해야 해!
         calculateAndSaveSemesterSummary(course.getSemester());
    }
    @Transactional
    public void updateGrade(Long courseId, CourseGradeUpdateRequestDto requestDto){
        //String으로 전송받은 성적 값을 열거형 Grade로 변환
        Grade grade = Grade.fromLetter(requestDto.getLetterGrade());
        //DB에서 id를 통해 해당 Course 불러오기
        Course course = courseRepository.findById(courseId)
                .orElseThrow(()->new IllegalArgumentException("존재하지 않거나 이미 삭제된 과목입니다."));
        // 삭제된 과목인지 확인
        if (course.getIsDeleted()) {
            throw new IllegalArgumentException("이미 삭제된 과목에는 성적을 입력할 수 없습니다.");
        }
        //불러온 Course에 성적관련 값 업데이트
        course.setGrade(grade);
        course.setCredit(requestDto.getCredit());
        course.setIsMajor(requestDto.getIsMajor());
        // 평균 성적 업데이트
        calculateAndSaveSemesterSummary(course.getSemester());
    }
    private void calculateAndSaveSemesterSummary(String semester){
        List<Course> courses = courseRepository.findBySemesterAndIsDeletedFalse(semester);

        double totalScore = 0.0;
        int gpaCredits = 0;
        int totalEarnedCredits = 0;

        for(Course c : courses){
            Grade grade = c.getGrade();
            if (grade == null || grade == Grade.NON_PASS) continue;

            totalEarnedCredits += c.getCredit();
            if(grade.isCountedInGpa()){
                gpaCredits += c.getCredit();
                totalScore += (grade.getScore() * c.getCredit());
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
