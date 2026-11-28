package com.bankcore.common.exception;

import java.time.Instant;
import java.util.Map;

public record ApiError(
        int status,
        String error,
        String message,
        Instant timestamp,
        Map<String, String> fieldErrors
) {
    public ApiError(int status, String error, String message) {
        this(status, error, message, Instant.now(), null);
    }
}
