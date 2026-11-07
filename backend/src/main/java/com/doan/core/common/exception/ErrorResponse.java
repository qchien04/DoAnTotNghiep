package com.doan.core.common.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.Map;

/**
 * Định dạng phản hồi lỗi chuẩn cho toàn bộ API hệ thống
 */
@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {
    private String code;
    private String message;
    private String errorDesc;
    private Map<String, String> errors;
    @Builder.Default
    private Instant timestamp = Instant.now();

    public static ErrorResponse of(String code, String message) {
        return ErrorResponse.builder()
                .code(code)
                .message(message)
                .build();
    }

    public static ErrorResponse of(String code, String message, String errorDesc) {
        return ErrorResponse.builder()
                .code(code)
                .message(message)
                .errorDesc(errorDesc)
                .build();
    }

    public static ErrorResponse of(String code, String message, String errorDesc, Map<String, String> errors) {
        return ErrorResponse.builder()
                .code(code)
                .message(message)
                .errorDesc(errorDesc)
                .errors(errors)
                .build();
    }
}
