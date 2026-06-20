CREATE DATABASE IF NOT EXISTS logs;

CREATE TABLE IF NOT EXISTS logs.raw_logs
(
    event_id UUID,
    timestamp DateTime64(3, 'UTC'),
    service LowCardinality(String),
    level LowCardinality(String),
    message String,
    trace_id String,
    method LowCardinality(String),
    path String,
    status_code UInt16,
    latency_ms UInt32,
    host LowCardinality(String)
)
ENGINE = MergeTree()
PARTITION BY toYYYYMMDD(timestamp)
ORDER BY (service, timestamp);

CREATE TABLE IF NOT EXISTS logs.metrics_1m
(
    service LowCardinality(String),
    window_start DateTime('UTC'),
    request_count UInt64,
    error_count UInt64,
    p50_latency Float64,
    p95_latency Float64,
    p99_latency Float64
)
ENGINE = MergeTree()
PARTITION BY toYYYYMMDD(window_start)
ORDER BY (service, window_start);
