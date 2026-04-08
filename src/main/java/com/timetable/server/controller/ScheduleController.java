package com.timetable.server.controller;

import com.timetable.server.dto.CourseResponseDto;
import com.timetable.server.dto.ScheduleCreateRequestDto;
import com.timetable.server.dto.ScheduleResponseDto;
import com.timetable.server.entity.Schedule;
import com.timetable.server.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/schedules")
@RequiredArgsConstructor
public class ScheduleController {
    private final ScheduleService service;
    @PostMapping
    public ResponseEntity<ScheduleResponseDto> createSchedule(@RequestBody ScheduleCreateRequestDto dto){
        //service에서 생성한 엔티티
        Schedule schedule = service.createSchedule(dto);
        //responsedto로 변환
        ScheduleResponseDto responseDto = new ScheduleResponseDto(schedule);
        return ResponseEntity.status(HttpStatus.CREATED).body(responseDto);
    }

    @GetMapping
    public ResponseEntity<List<ScheduleResponseDto>> getAllSchedules(){
        List<ScheduleResponseDto> response = service.getAllSchedules();
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<String> updateSchedule(@PathVariable Long id, @RequestBody ScheduleCreateRequestDto dto){
        Schedule schedule = service.updateSchedule(id,dto);

        return ResponseEntity.ok("일정 갱신 완료");
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteSchedule(@PathVariable Long id){
        service.deleteSchedule(id);
        return ResponseEntity.ok("일정 삭제 완료");
    }

}
