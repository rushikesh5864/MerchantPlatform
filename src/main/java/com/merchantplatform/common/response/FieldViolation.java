package com.merchantplatform.common.response;

/**
 * One rejected input field, returned in the {@code data} of a 400 validation response.
 */
public record FieldViolation(String field, String message) {
}
