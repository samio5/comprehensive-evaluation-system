package com.sam.evaluation.common;

import lombok.Getter;

/**
 * Thrown by services when a business rule is broken. {@link GlobalExceptionHandler} turns it into a
 * {@link Result} whose code is also used as the HTTP status.
 */
@Getter
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    /** 400: the request data is invalid. */
    public static BusinessException badRequest(String message) {
        return new BusinessException(400, message);
    }

    /** 401: not logged in or wrong credentials. */
    public static BusinessException unauthorized(String message) {
        return new BusinessException(401, message);
    }

    /** 403: logged in, but not allowed to touch this data. */
    public static BusinessException forbidden(String message) {
        return new BusinessException(403, message);
    }

    /** 404: the record does not exist. */
    public static BusinessException notFound(String message) {
        return new BusinessException(404, message);
    }

    /** 409: the action conflicts with the current state (duplicate, illegal status change). */
    public static BusinessException conflict(String message) {
        return new BusinessException(409, message);
    }
}
