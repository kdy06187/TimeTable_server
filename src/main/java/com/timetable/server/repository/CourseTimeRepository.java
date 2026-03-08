package com.timetable.server.repository;

import com.timetable.server.entity.CourseTime;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseTimeRepository extends JpaRepository<CourseTime,Long> {
}
