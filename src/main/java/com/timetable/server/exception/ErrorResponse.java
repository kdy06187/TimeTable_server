package com.timetable.server.exception;

public record ErrorResponse(String code, String message) {

    public static ErrorResponse of(ErrorCode errorCode) {
        return new ErrorResponse(errorCode.name(), errorCode.message());
    }

    // 고정 문장 대신 검증 메시지를 넣을 때만 쓴다. 처리기 밖에서 자유 문장을 만들지 못하게 패키지 안에서만 연다.
    static ErrorResponse of(ErrorCode errorCode, String message) {
        return new ErrorResponse(errorCode.name(), message);
    }
}
