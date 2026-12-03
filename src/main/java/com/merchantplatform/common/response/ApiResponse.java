package com.merchantplatform.common.response;

import java.time.Instant;

/**
 * Standard envelope for every API response, success or error.
 *
 * @param success   whether the request succeeded
 * @param message   human-readable outcome; never contains internal details
 * @param data      payload, or {@code null} (validation errors carry their field list here)
 * @param timestamp server time in UTC
 */
public record ApiResponse<T>(boolean success, String message, T data, Instant timestamp) {

    public static <T> ApiResponse<T> success(String message, T data) {
        return new ApiResponse<>(true, message, data, Instant.now());
    }

    public static <T> ApiResponse<T> success(T data) {
        return success("OK", data);
    }

    public static <T> ApiResponse<T> error(String message) {
        return new ApiResponse<>(false, message, null, Instant.now());
    }

    public static <T> ApiResponse<T> error(String message, T data) {
        return new ApiResponse<>(false, message, data, Instant.now());
    }
}
