package com.logpipeline.api.model;

public record ServiceActivity(
        String service,
        long requestCount,
        long errorCount
) {
}
