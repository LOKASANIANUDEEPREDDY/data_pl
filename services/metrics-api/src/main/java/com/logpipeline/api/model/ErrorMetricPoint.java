package com.logpipeline.api.model;

public record ErrorMetricPoint(
        String service,
        String windowStart,
        long errorCount,
        long requestCount
) {
}
