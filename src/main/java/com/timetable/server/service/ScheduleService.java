package com.timetable.server.service;

import com.timetable.server.dto.ScheduleCreateRequestDto;
import com.timetable.server.dto.ScheduleResponseDto;
import com.timetable.server.entity.Schedule;
import com.timetable.server.exception.ApiException;
import com.timetable.server.exception.ErrorCode;
import com.timetable.server.repository.ScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ScheduleService {
    private final ScheduleRepository repository;

    @Transactional
    public ScheduleResponseDto createSchedule(ScheduleCreateRequestDto dto){
        Schedule savedSchedule = repository.save(dto.toEntity());
        return new ScheduleResponseDto(savedSchedule);
    }

    @Transactional(readOnly = true)
    public List<ScheduleResponseDto> getAllSchedules(){
        return repository.findAll().stream()
                .map(ScheduleResponseDto::new)
                .toList();
    }

    @Transactional
    public ScheduleResponseDto updateSchedule(Long id, ScheduleCreateRequestDto dto){
        Schedule schedule = loadSchedule(id);
        schedule.setSchedule(dto);
        return new ScheduleResponseDto(schedule);
    }

    @Transactional
    public void deleteSchedule(Long id){
        repository.delete(loadSchedule(id));
    }

    // 한 건 조회는 이 메서드 한 곳에서만 한다.
    private Schedule loadSchedule(Long id){
        return repository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.SCHEDULE_NOT_FOUND));
    }
}
