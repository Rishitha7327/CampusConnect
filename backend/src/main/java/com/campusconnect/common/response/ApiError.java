package com.campusconnect.common.response;

import java.time.Instant;
import java.util.Map;

import org.springframework.http.HttpStatusCode;
import org.slf4j.MDC;

/** Standard error body returned by the API. Never contains stack traces or internal details. */
public record ApiError(
        Instant timestamp,
        int status,
        String code,
        String message,
        String requestId,
        Map<String, String> details) {

    public ApiError {
        details = Map.copyOf(details);
    }

    public static ApiError of(HttpStatusCode status, String code, String message) {
        return of(status, code, message, Map.of());
    }

    public static ApiError of(
            HttpStatusCode status, String code, String message, Map<String, String> details) {
        return new ApiError(Instant.now(), status.value(), code, message,
                MDC.get("requestId"), details);
    }
}
