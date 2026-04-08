package com.timetable.server.service;

import com.timetable.server.dto.CourseResponseDto;
import com.timetable.server.dto.ScheduleCreateRequestDto;
import com.timetable.server.dto.ScheduleResponseDto;
import com.timetable.server.entity.Schedule;
import com.timetable.server.repository.ScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ScheduleService {
    private final ScheduleRepository repository;

    @Transactional
    public Schedule createSchedule(ScheduleCreateRequestDto dto){
        //dto를 entity로 변경
        Schedule newSchedule = dto.toEntity();
        //repository에 저장
        Schedule savedSchedule = repository.save(newSchedule);
        //리턴
        return savedSchedule;
    }
    @Transactional(readOnly = true)
    public List<ScheduleResponseDto> getAllSchedules(){
        List<Schedule> schedules = repository.findAll();

        return schedules.stream()
                .map(ScheduleResponseDto::new)
                .collect(Collectors.toList());
    }

    @Transactional
    public Schedule updateSchedule(Long id, ScheduleCreateRequestDto dto){
        // id로 기존 Schedule 가져오기
        Schedule schedule = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 과목입니다."));
        // dto의 값을 Entity에 저장
        schedule.setSchedule(dto);
        return schedule;
    }

    @Transactional
    public void deleteSchedule(Long id){
        repository.deleteById(id);
    }
}
