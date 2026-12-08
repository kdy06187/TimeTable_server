package com.timetable.server.exception;

/**
 * 서비스가 던지는 "예상된" 실패. 응답 문장은 ErrorCode의 고정 문장만 쓴다.
 * 자유 문장 생성자를 두지 않아 내부 정보나 사용자 입력이 응답에 섞이지 않게 한다.
 */
public class ApiException extends RuntimeException {

    private final ErrorCode errorCode;

    public ApiException(ErrorCode errorCode) {
        super(errorCode.name());
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
