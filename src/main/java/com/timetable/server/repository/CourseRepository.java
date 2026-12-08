package com.timetable.server.repository;

import com.timetable.server.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course,Long> {
    Optional<Course> findByIdAndIsDeletedFalse(Long id);
    List<Course> findAllByIsDeletedFalse();
    List<Course> findBySemesterAndIsDeletedFalse(String semester);
}
