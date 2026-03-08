package com.timetable.server.dto;

import com.timetable.server.entity.Course;
import com.timetable.server.entity.CourseTime;

import com.timetable.server.entity.Grade;
import lombok.Getter;

import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

@Getter
public class CourseResponseDto {
    private Long id; // DB에 저장된 고유 번호 (나중에 삭제/수정할 때 필요함!)
    private String semester;
    private String title;
    private String professor;
    private String room;
    private Integer credit;
    private Boolean isMajor;
    private Boolean isOnline;
    private String grade;
    private List<TimeDto> times;

    public CourseResponseDto(Course course) {
        this.id = course.getId();
        this.semester = course.getSemester();
        this.title = course.getTitle();
        this.professor = course.getProfessor();
        this.room = course.getRoom();
        this.credit = course.getCredit();
        this.isMajor = course.getIsMajor();
        this.isOnline = course.getIsOnline();
        this.grade = (course.getGrade() != null) ? course.getGrade().getLetter() : null;

        // 자식들(시간표)도 꺼내서 미니 상자(TimeDto)에 하나씩 옮겨 담아 배열로 만듭니다.
        this.times = course.getCourseTimes().stream()
                .map(TimeDto::new)
                .collect(Collectors.toList());
    }
    @Getter
    public static class TimeDto {
        private Integer dayOfWeek;
        private Integer timeStart;
        private Integer timeEnd;

        public TimeDto(CourseTime time) {
            this.dayOfWeek = time.getDayOfWeek();
            this.timeStart = time.getTimeStart();
            this.timeEnd = time.getTimeEnd();
        }
    }
}
