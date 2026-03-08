package com.timetable.server.entity;

import lombok.Getter;

@Getter
public enum Grade {
    A_PLUS("A+", 4.5, true),
    A_ZERO("A0", 4.0, true),
    B_PLUS("B+", 3.5, true),
    B_ZERO("B0", 3.0, true),
    C_PLUS("C+", 2.5, true),
    C_ZERO("C0", 2.0, true),
    D_PLUS("D+", 1.5, true),
    D_ZERO("D0", 1.0, true),
    F("F", 0.0, true),
    PASS("P", 0.0, false),      // 💡 P: 점수는 0이지만, 평점 계산(GPA)에 안 들어감!
    NON_PASS("NP", 0.0, false); // 💡 NP: 평점 계산(GPA)에 안 들어감!

    private final String letter;
    private final double score;
    private final boolean isCountedInGpa;

    Grade(String letter,double score,boolean isCountedInGpa){
        this.letter = letter;
        this.score = score;
        this.isCountedInGpa = isCountedInGpa;
    }

    public static Grade fromLetter(String letter){
        for(Grade grade : Grade.values()){
            if(grade.getLetter().equals(letter)){
                return grade;
            }
        }
        throw new IllegalArgumentException("잘못된 성적 데이터입니다."+letter);
    }
}
