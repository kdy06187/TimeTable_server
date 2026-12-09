package com.timetable.server.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;

import java.util.List;

@Getter
public class CourseCreateRequestDto {
    @NotBlank(message = "학기를 입력해 주세요.")
    @Size(max = 20, message = "학기는 20자 이하로 입력해 주세요.")
    private String semester;

    @NotBlank(message = "과목명을 입력해 주세요.")
    @Size(max = 100, message = "과목명은 100자 이하로 입력해 주세요.")
    private String title;

    @Size(max = 50, message = "교수명은 50자 이하로 입력해 주세요.")
    private String professor;

    @Size(max = 50, message = "강의실은 50자 이하로 입력해 주세요.")
    private String room;

    @NotNull(message = "온라인 여부를 입력해 주세요.")
    private Boolean isOnline;

    @NotNull(message = "학점을 입력해 주세요.")
    @Min(value = 1, message = "학점은 1~4 사이로 입력해 주세요.")
    @Max(value = 4, message = "학점은 1~4 사이로 입력해 주세요.")
    private Integer credit;

    // 없거나 빈 배열이면 시간 없는 과목(온라인 등). 원소 하나하나도 아래 TimeDto 규칙으로 검사한다.
    @Size(max = 20, message = "수업 시간은 20개까지 입력할 수 있습니다.")
    private List<@NotNull(message = "시간 정보가 올바르지 않습니다.") @Valid TimeDto> times;

    @Getter
    public static class TimeDto{
        @NotNull(message = "요일은 월~금 중에서 선택해 주세요.")
        @Min(value = 0, message = "요일은 월~금 중에서 선택해 주세요.")
        @Max(value = 4, message = "요일은 월~금 중에서 선택해 주세요.")
        private Integer dayOfWeek;

        @NotNull(message = "시작 교시는 1~10 사이여야 합니다.")
        @Min(value = 1, message = "시작 교시는 1~10 사이여야 합니다.")
        @Max(value = 10, message = "시작 교시는 1~10 사이여야 합니다.")
        private Integer timeStart;

        // 끝 교시가 아니라 연속으로 듣는 교시의 개수다.
        @NotNull(message = "교시 수는 1 이상이어야 합니다.")
        @Min(value = 1, message = "교시 수는 1 이상이어야 합니다.")
        @Max(value = 10, message = "교시 수는 1~10 사이여야 합니다.")
        private Integer timeEnd;

        @AssertTrue(message = "수업이 10교시를 넘을 수 없습니다.")
        public boolean isWithinPeriods() {
            return endsWithinLastPeriod(timeStart, timeEnd);
        }
    }

    /** 끝 교시(시작 + 교시 수 - 1)가 10교시 이내인지. 값이 없으면 다른 규칙이 막으므로 여기선 통과시킨다. */
    static boolean endsWithinLastPeriod(Integer timeStart, Integer periodCount) {
        if (timeStart == null || periodCount == null) {
            return true;
        }
        // int로 더하면 아주 큰 값에서 넘쳐 음수가 되어 검사를 통과할 수 있어 long으로 계산한다.
        long lastPeriod = (long) timeStart + periodCount - 1;
        return lastPeriod <= 10;
    }
}
