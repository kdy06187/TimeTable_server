package com.timetable.server.entity;

import com.timetable.server.dto.CourseCreateRequestDto;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "course")
@Getter
@Setter
@NoArgsConstructor
@SQLRestriction("is_deleted = false")
public class Course {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false,length = 20)
    private String semester;

    @Column(nullable = false,length = 100)
    private String title;

    @Column(length = 50)
    private String professor;

    @Column(length = 50)
    private String room;

    private Integer credit;

    @Column(nullable = false)
    private Boolean isMajor = false;

    @Column(nullable = false)
    private  Boolean isOnline = false;

    // null이면 아직 성적을 입력하지 않은 과목(미입력)이다.
    @Enumerated(EnumType.STRING)
    private Grade grade;

    @Column(nullable = false)
    private Boolean isDeleted = false;

    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CourseTime> courseTimes = new ArrayList<>();

    public Course(CourseCreateRequestDto dto){
        this.semester = dto.getSemester();
        this.title = dto.getTitle();
        this.professor = dto.getProfessor();
        this.room = dto.getRoom();
        this.credit = dto.getCredit();
        this.isOnline = dto.getIsOnline();
        if(dto.getTimes() != null){
            for(CourseCreateRequestDto.TimeDto timeDto : dto.getTimes()){
                CourseTime courseTime = new CourseTime();
                courseTime.setDayOfWeek(timeDto.getDayOfWeek());
                courseTime.setTimeStart(timeDto.getTimeStart());
                courseTime.setTimeEnd(timeDto.getTimeEnd());

                courseTimes.add(courseTime);
                courseTime.setCourse(this);
            }
        }
    }

}
