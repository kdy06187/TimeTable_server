package com.timetable.server.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "semester_grade_summary")
@Getter
@Setter
@NoArgsConstructor
public class SemesterGradeSummary {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false,length = 20)
    private String semester;

    @Column(nullable = false)
    private Double totalGpa = 0.0;

    @Column(nullable = false)
    private Integer totalEarnedCredits = 0;

    public SemesterGradeSummary(String semester) {
        this.semester = semester;
    }
}
