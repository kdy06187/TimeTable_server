package com.timetable.server.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;

@Getter
public class CourseGradeUpdateRequestDto {
    @Pattern(regexp = "A\\+|A0|B\\+|B0|C\\+|C0|D\\+|D0|F|P|NP", message = "성적 값이 올바르지 않습니다.")
    private String letterGrade;

    @NotNull(message = "학점을 입력해 주세요.")
    @Min(value = 1, message = "학점은 1~4 사이로 입력해 주세요.")
    @Max(value = 4, message = "학점은 1~4 사이로 입력해 주세요.")
    private Integer credit;

    @NotNull(message = "전공 여부를 입력해 주세요.")
    private Boolean isMajor;
}
