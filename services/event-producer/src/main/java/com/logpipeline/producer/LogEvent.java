package com.logpipeline.producer;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record LogEvent(
        String event_id,
        Instant timestamp,
        String service,
        String level,
        String message,
        String trace_id,
        String method,
        String path,
        int status_code,
        int latency_ms,
        String host
) {
}
