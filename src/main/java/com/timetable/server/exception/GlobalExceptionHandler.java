package com.timetable.server.exception;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import lombok.extern.slf4j.Slf4j;
import org.apache.tomcat.util.http.InvalidParameterException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * 모든 실패를 {code, message} JSON 한 가지 모양으로 바꾼다.
 * 응답에는 고정 문장만 넣고, 예외 원문·스택은 500일 때 서버 로그에만 남긴다.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String SEMESTER_PARAM = "semester";
    private static final String MISSING_SEMESTER_MESSAGE = "학기를 입력해 주세요.";

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApi(ApiException ex) {
        return respond(ex.getErrorCode());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBodyValidation(MethodArgumentNotValidException ex) {
        String message = firstFieldErrorMessage(ex.getBindingResult().getFieldErrors());
        if (message == null) {
            message = firstMessage(ex.getBindingResult().getGlobalErrors());
        }
        return respondValidation(message);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleParameterValidation(HandlerMethodValidationException ex) {
        return respondValidation(firstMessage(ex.getAllErrors()));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex) {
        if (SEMESTER_PARAM.equals(ex.getParameterName())) {
            return respond(ErrorCode.INVALID_REQUEST, MISSING_SEMESTER_MESSAGE);
        }
        return respond(ErrorCode.INVALID_REQUEST);
    }

    // JSON 문법 오류·타입 불일치(본문), 경로 변수·쿼리 타입 오류, UTF-8이 아닌 쿼리
    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            InvalidParameterException.class
    })
    public ResponseEntity<ErrorResponse> handleMalformedRequest(Exception ex) {
        return respond(ErrorCode.INVALID_REQUEST);
    }

    /**
     * 위에서 잡지 않은 나머지. 없는 경로(404)·메서드 불일치(405)·JSON 아닌 본문(415) 같은
     * Spring 표준 예외는 상태 코드를 가지고 있어 그 값으로 분류하고, 나머지는 모두 500이다.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleOthers(Exception ex) {
        if (ex instanceof org.springframework.web.ErrorResponse springError) {
            HttpStatusCode status = springError.getStatusCode();
            if (status.is4xxClientError()) {
                return respond(toErrorCode(status));
            }
        }
        // 요청 본문이나 비밀 값은 남기지 않고 예외 스택만 남긴다.
        log.error("처리하지 못한 서버 오류", ex);
        return respond(ErrorCode.INTERNAL_ERROR);
    }

    static ErrorCode toErrorCode(HttpStatusCode status) {
        if (status.value() == HttpStatus.NOT_FOUND.value()) {
            return ErrorCode.NOT_FOUND;
        }
        if (status.value() == HttpStatus.METHOD_NOT_ALLOWED.value()) {
            return ErrorCode.METHOD_NOT_ALLOWED;
        }
        if (status.value() == HttpStatus.UNSUPPORTED_MEDIA_TYPE.value()) {
            return ErrorCode.UNSUPPORTED_MEDIA_TYPE;
        }
        return ErrorCode.INVALID_REQUEST;
    }

    /** 여러 필드가 틀렸으면 필드 이름 알파벳순으로 첫 번째 메시지 하나만 고른다. */
    static String firstFieldErrorMessage(List<FieldError> fieldErrors) {
        return fieldErrors.stream()
                .sorted(Comparator.comparing(FieldError::getField))
                .map(FieldError::getDefaultMessage)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private static String firstMessage(List<? extends MessageSourceResolvable> errors) {
        return errors.stream()
                .map(MessageSourceResolvable::getDefaultMessage)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private ResponseEntity<ErrorResponse> respondValidation(String message) {
        if (message == null) {
            return respond(ErrorCode.VALIDATION_FAILED);
        }
        return respond(ErrorCode.VALIDATION_FAILED, message);
    }

    private ResponseEntity<ErrorResponse> respond(ErrorCode errorCode) {
        return respond(errorCode, errorCode.message());
    }

    private ResponseEntity<ErrorResponse> respond(ErrorCode errorCode, String message) {
        return ResponseEntity.status(errorCode.status()).body(ErrorResponse.of(errorCode, message));
    }
}
