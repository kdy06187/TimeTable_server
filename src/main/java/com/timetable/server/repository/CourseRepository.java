package com.timetable.server.repository;

import com.timetable.server.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseRepository extends JpaRepository<Course,Long> {
    List<Course> findAllBySemester(String semester);
    List<Course> findBySemesterAndIsDeletedFalse(String semester);

}
