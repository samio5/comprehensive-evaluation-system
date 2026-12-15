package com.sam.evaluation.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Uniform JSON body for every API response: {@code {"code": 200, "message": "ok", "data": ...}}.
 * Errors use the same shape, with {@code code} equal to the HTTP status.
 *
 * @param <T> type of the payload in {@code data}
 */
@Getter
@AllArgsConstructor
public class Result<T> {

    private final int code;
    private final String message;
    private final T data;

    /** Success without a payload. */
    public static <T> Result<T> ok() {
        return new Result<>(200, "ok", null);
    }

    /** Success with a payload. */
    public static <T> Result<T> ok(T data) {
        return new Result<>(200, "ok", data);
    }

    /** Failure with the given code (400, 401, 403, 404, 409 or 500) and a readable message. */
    public static <T> Result<T> error(int code, String message) {
        return new Result<>(code, message, null);
    }
}
