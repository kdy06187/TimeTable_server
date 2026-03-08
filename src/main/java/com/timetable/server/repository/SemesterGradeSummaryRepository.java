package com.timetable.server.repository;

import com.timetable.server.entity.Course;
import com.timetable.server.entity.SemesterGradeSummary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SemesterGradeSummaryRepository extends JpaRepository<SemesterGradeSummary, Long> {
    Optional<SemesterGradeSummary> findBySemester(String semester);
}
