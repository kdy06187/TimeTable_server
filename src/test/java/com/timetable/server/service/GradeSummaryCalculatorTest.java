package com.timetable.server.service;

import com.timetable.server.entity.Course;
import com.timetable.server.entity.Grade;
import com.timetable.server.service.GradeSummaryCalculator.SummaryResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class GradeSummaryCalculatorTest {

    @ParameterizedTest(name = "{0}")
    @MethodSource("commonSummaryCases")
    void calculate_matchesCommonSemesterSummaryRules(
            String caseName,
            List<Course> courses,
            double expectedGpa,
            double expectedEarnedCredits
    ) {
        SummaryResult result = GradeSummaryCalculator.calculate(courses);

        assertThat(result.gpa()).isEqualTo(expectedGpa);
        assertThat(result.earnedCredits()).isEqualTo(expectedEarnedCredits);
    }

    static Stream<Arguments> commonSummaryCases() {
        return Stream.of(
                Arguments.of(
                        "K-T1: A+ 3학점과 미입력 3학점이면 미입력을 제외해 평점 4.5, 취득 학점 3.0",
                        List.of(course(Grade.A_PLUS, 3), course(null, 3)),
                        4.5,
                        3.0
                ),
                Arguments.of(
                        "K-T2: F 3학점과 A0 3학점이면 F를 평점 분모에 넣고 취득 학점에서 제외해 평점 2.0, 취득 학점 3.0",
                        List.of(course(Grade.F, 3), course(Grade.A_ZERO, 3)),
                        2.0,
                        3.0
                ),
                Arguments.of(
                        "K-T3: P 2학점과 A+ 3학점이면 P를 평점에서 제외하고 취득 학점에 포함해 평점 4.5, 취득 학점 5.0",
                        List.of(course(Grade.PASS, 2), course(Grade.A_PLUS, 3)),
                        4.5,
                        5.0
                ),
                Arguments.of(
                        "K-T4: NP 1학점과 B+ 3학점이면 NP를 평점과 취득 학점에서 제외해 평점 3.5, 취득 학점 3.0",
                        List.of(course(Grade.NON_PASS, 1), course(Grade.B_PLUS, 3)),
                        3.5,
                        3.0
                ),
                Arguments.of(
                        "K-T5: 미입력 3학점만 있으면 평점 0.0, 취득 학점 0.0",
                        List.of(course(null, 3)),
                        0.0,
                        0.0
                ),
                Arguments.of(
                        "K-T6: 과목이 없으면 평점 0.0, 취득 학점 0.0",
                        List.of(),
                        0.0,
                        0.0
                ),
                Arguments.of(
                        "K-T7: A+ 3학점과 삭제된 B0 3학점이면 삭제된 과목을 제외해 평점 4.5, 취득 학점 3.0",
                        List.of(course(Grade.A_PLUS, 3), deletedCourse(Grade.B_ZERO, 3)),
                        4.5,
                        3.0
                )
        );
    }

    @Test
    void calculate_treatsNullCreditCourseAsZeroCredits() {
        List<Course> courses = List.of(
                course(Grade.A_PLUS, null),
                course(Grade.B_ZERO, 3)
        );

        SummaryResult result = GradeSummaryCalculator.calculate(courses);

        assertThat(result.gpa()).isEqualTo(3.0);
        assertThat(result.earnedCredits()).isEqualTo(3.0);
    }

    @Test
    void calculate_whenOnlyNullCreditCourseExists_returnsZeroGpaAndZeroCredits() {
        List<Course> courses = List.of(course(Grade.A_PLUS, null));

        SummaryResult result = GradeSummaryCalculator.calculate(courses);

        assertThat(result.gpa()).isEqualTo(0.0);
        assertThat(result.earnedCredits()).isEqualTo(0.0);
    }

    @Test
    void calculate_computesWeightedGpaForDifferentCredits() {
        List<Course> courses = List.of(
                course(Grade.A_ZERO, 3),
                course(Grade.B_PLUS, 2)
        );

        SummaryResult result = GradeSummaryCalculator.calculate(courses);

        assertThat(result.gpa()).isEqualTo(3.8);
        assertThat(result.earnedCredits()).isEqualTo(5.0);
    }

    @Test
    void calculate_roundsGpaUpToTwoDecimalPlaces() {
        List<Course> courses = List.of(
                course(Grade.A_PLUS, 2),
                course(Grade.B_PLUS, 1)
        );

        SummaryResult result = GradeSummaryCalculator.calculate(courses);

        assertThat(result.gpa()).isEqualTo(4.17);
        assertThat(result.earnedCredits()).isEqualTo(3.0);
    }

    @Test
    void calculate_roundsGpaDownToTwoDecimalPlaces() {
        List<Course> courses = List.of(
                course(Grade.A_ZERO, 1),
                course(Grade.B_ZERO, 2)
        );

        SummaryResult result = GradeSummaryCalculator.calculate(courses);

        assertThat(result.gpa()).isEqualTo(3.33);
        assertThat(result.earnedCredits()).isEqualTo(3.0);
    }

    @Test
    void calculate_whenOnlyPassCourseExists_returnsZeroGpaAndCountsEarnedCredits() {
        List<Course> courses = List.of(course(Grade.PASS, 2));

        SummaryResult result = GradeSummaryCalculator.calculate(courses);

        assertThat(result.gpa()).isEqualTo(0.0);
        assertThat(result.earnedCredits()).isEqualTo(2.0);
    }

    @Test
    void calculate_whenOnlyFailAndNonPassCoursesExist_returnsZeroGpaAndZeroCredits() {
        List<Course> courses = List.of(
                course(Grade.F, 3),
                course(Grade.NON_PASS, 2)
        );

        SummaryResult result = GradeSummaryCalculator.calculate(courses);

        assertThat(result.gpa()).isEqualTo(0.0);
        assertThat(result.earnedCredits()).isEqualTo(0.0);
    }

    @Test
    void calculate_whenAllCoursesAreDeleted_returnsZeroGpaAndZeroCredits() {
        List<Course> courses = List.of(
                deletedCourse(Grade.A_PLUS, 3),
                deletedCourse(Grade.PASS, 2)
        );

        SummaryResult result = GradeSummaryCalculator.calculate(courses);

        assertThat(result.gpa()).isEqualTo(0.0);
        assertThat(result.earnedCredits()).isEqualTo(0.0);
    }

    private static Course course(Grade grade, Integer credit) {
        Course course = new Course();
        course.setSemester("1학년 1학기");
        course.setTitle("테스트 과목");
        course.setGrade(grade);
        course.setCredit(credit);
        return course;
    }

    private static Course deletedCourse(Grade grade, Integer credit) {
        Course course = course(grade, credit);
        course.setIsDeleted(true);
        return course;
    }
}
