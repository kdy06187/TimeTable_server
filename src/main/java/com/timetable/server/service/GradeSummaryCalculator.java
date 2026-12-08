package com.timetable.server.service;

import com.timetable.server.entity.Course;
import com.timetable.server.entity.Grade;

import java.util.List;

/**
 * 한 학기 과목 목록으로 평점과 취득 학점을 계산한다. DB·스프링 없이 값만 다루는 순수 계산이다.
 *
 *   성적      | 평점 계산          | 취득 학점
 *   미입력    | 제외               | 제외
 *   A+ ~ D0   | 점수 x 학점        | 포함
 *   F         | 0 x 학점(분모 포함) | 제외
 *   P         | 제외               | 포함
 *   NP        | 제외               | 제외
 */
public final class GradeSummaryCalculator {

    public record SummaryResult(double gpa, double earnedCredits) {}

    private GradeSummaryCalculator() {
    }

    public static SummaryResult calculate(List<Course> courses) {
        double scoreSum = 0.0;
        double gpaCredits = 0.0;
        double earnedCredits = 0.0;

        for (Course course : courses) {
            Grade grade = course.getGrade();
            if (isDeleted(course) || grade == null) {
                continue;
            }
            double credit = creditOf(course);

            if (grade.isCountedInGpa()) {
                scoreSum += grade.getScore() * credit;
                gpaCredits += credit;
            }
            if (isEarned(grade)) {
                earnedCredits += credit;
            }
        }

        double gpa = (gpaCredits == 0.0) ? 0.0 : roundToTwoDecimals(scoreSum / gpaCredits);
        return new SummaryResult(gpa, earnedCredits);
    }

    // F는 평점에는 들어가지만 학점을 딴 것은 아니고, NP도 따지 못한 학점이다.
    static boolean isEarned(Grade grade) {
        return grade != Grade.F && grade != Grade.NON_PASS;
    }

    // 예전 데이터에는 학점이 비어 있는 과목이 있을 수 있어 0학점으로 본다.
    private static double creditOf(Course course) {
        return course.getCredit() == null ? 0.0 : course.getCredit();
    }

    private static boolean isDeleted(Course course) {
        return Boolean.TRUE.equals(course.getIsDeleted());
    }

    private static double roundToTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
