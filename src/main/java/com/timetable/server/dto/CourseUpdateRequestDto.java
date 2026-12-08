package com.timetable.server.dto;

import com.timetable.server.dto.CourseCreateRequestDto.TimeDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;

import java.util.List;

/**
 * 과목 수정 요청. 모든 필드가 선택이고 보낸(null 아닌) 필드만 바뀐다.
 * @NotBlank는 null도 거부하므로 쓰지 않고, "보냈다면 공백만은 안 됨"을 @Pattern으로 표현한다.
 */
@Getter
public class CourseUpdateRequestDto {
    // (?s): 줄바꿈이 섞여 있어도 공백 아닌 글자가 하나라도 있으면 통과
    private static final String HAS_TEXT = "(?s).*\\S.*";

    @Pattern(regexp = HAS_TEXT, message = "학기를 입력해 주세요.")
    @Size(max = 20, message = "학기는 20자 이하로 입력해 주세요.")
    private String semester;

    @Pattern(regexp = HAS_TEXT, message = "과목명을 입력해 주세요.")
    @Size(max = 100, message = "과목명은 100자 이하로 입력해 주세요.")
    private String title;

    @Size(max = 50, message = "교수명은 50자 이하로 입력해 주세요.")
    private String professor;

    @Size(max = 50, message = "강의실은 50자 이하로 입력해 주세요.")
    private String room;

    private Boolean isOnline;

    @Min(value = 1, message = "학점은 1~4 사이로 입력해 주세요.")
    @Max(value = 4, message = "학점은 1~4 사이로 입력해 주세요.")
    private Integer credit;

    // 보내면 기존 시간 전체를 이 목록으로 바꾼다.
    @Size(max = 20, message = "수업 시간은 20개까지 입력할 수 있습니다.")
    private List<@NotNull(message = "시간 정보가 올바르지 않습니다.") @Valid TimeDto> times;
}
