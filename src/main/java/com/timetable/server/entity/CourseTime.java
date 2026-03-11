package com.timetable.server.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalTime;

@Entity
@Table(name = "course_time") // MySQL의 'course_time' 테이블과 연결!
@Getter
@Setter
@NoArgsConstructor
public class CourseTime {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY) // 실무 국룰: 필요할 때만 부모 정보를 가져옴 (LAZY)
    @JoinColumn(name = "course_id", nullable = false) // DB의 어떤 컬럼과 연결할지 지정
    private Course course;

    @Column(nullable = false)
    private Integer dayOfWeek;

    @Column(nullable = false)
    private Integer timeStart;

    @Column(nullable = false)
    private Integer timeEnd;

    public CourseTime(Integer dayOfWeek, Integer timeStart, Integer timeEnd) {
        this.dayOfWeek = dayOfWeek;
        this.timeStart = timeStart;
        this.timeEnd = timeEnd;
    }
}
