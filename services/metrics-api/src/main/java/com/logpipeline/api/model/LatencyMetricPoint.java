package com.logpipeline.api.model;

public record LatencyMetricPoint(
        String service,
        String windowStart,
        double p50Latency,
        double p95Latency,
        double p99Latency,
        long requestCount
) {
}
