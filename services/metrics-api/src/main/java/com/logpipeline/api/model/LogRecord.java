package com.logpipeline.api.model;

public record LogRecord(
        String eventId,
        String timestamp,
        String service,
        String level,
        String message,
        String traceId,
        String method,
        String path,
        int statusCode,
        int latencyMs,
        String host
) {
}
