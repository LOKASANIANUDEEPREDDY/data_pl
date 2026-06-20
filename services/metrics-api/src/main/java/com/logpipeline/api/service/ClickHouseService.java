package com.logpipeline.api.service;

import com.logpipeline.api.model.ErrorMetricPoint;
import com.logpipeline.api.model.LatencyMetricPoint;
import com.logpipeline.api.model.LogRecord;
import com.logpipeline.api.model.ServiceActivity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class ClickHouseService {

    private final JdbcTemplate jdbcTemplate;

    public ClickHouseService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<ServiceActivity> listServices() {
        return jdbcTemplate.query("""
                SELECT
                    service,
                    count() AS request_count,
                    countIf(level = 'ERROR') AS error_count
                FROM raw_logs
                WHERE timestamp >= now() - INTERVAL 1 HOUR
                GROUP BY service
                ORDER BY request_count DESC
                """, (rs, rowNum) -> new ServiceActivity(
                rs.getString("service"),
                rs.getLong("request_count"),
                rs.getLong("error_count")
        ));
    }

    public List<ErrorMetricPoint> errorMetrics(String service, Instant from, Instant to) {
        return jdbcTemplate.query("""
                SELECT
                    service,
                    formatDateTime(window_start, '%Y-%m-%dT%H:%i:%S') AS window_start,
                    error_count,
                    request_count
                FROM metrics_1m
                WHERE service = ?
                  AND window_start >= parseDateTimeBestEffort(?)
                  AND window_start <= parseDateTimeBestEffort(?)
                ORDER BY window_start ASC
                """,
                ps -> {
                    ps.setString(1, service);
                    ps.setString(2, from.toString());
                    ps.setString(3, to.toString());
                },
                this::mapErrorMetricPoint
        );
    }

    public List<LatencyMetricPoint> latencyMetrics(String service, Instant from, Instant to) {
        return jdbcTemplate.query("""
                SELECT
                    service,
                    formatDateTime(window_start, '%Y-%m-%dT%H:%i:%S') AS window_start,
                    p50_latency,
                    p95_latency,
                    p99_latency,
                    request_count
                FROM metrics_1m
                WHERE service = ?
                  AND window_start >= parseDateTimeBestEffort(?)
                  AND window_start <= parseDateTimeBestEffort(?)
                ORDER BY window_start ASC
                """,
                ps -> {
                    ps.setString(1, service);
                    ps.setString(2, from.toString());
                    ps.setString(3, to.toString());
                },
                this::mapLatencyMetricPoint
        );
    }

    public List<LogRecord> recentLogs(String service, String level, int limit) {
        StringBuilder sql = new StringBuilder("""
                SELECT
                    toString(event_id) AS event_id,
                    formatDateTime(timestamp, '%Y-%m-%dT%H:%i:%S') AS timestamp,
                    service,
                    level,
                    message,
                    trace_id,
                    method,
                    path,
                    status_code,
                    latency_ms,
                    host
                FROM raw_logs
                WHERE 1 = 1
                """);

        if (service != null && !service.isBlank()) {
            sql.append(" AND service = ?");
        }
        if (level != null && !level.isBlank()) {
            sql.append(" AND level = ?");
        }
        sql.append(" ORDER BY timestamp DESC LIMIT ?");

        return jdbcTemplate.query(sql.toString(), ps -> {
            int index = 1;
            if (service != null && !service.isBlank()) {
                ps.setString(index++, service);
            }
            if (level != null && !level.isBlank()) {
                ps.setString(index++, level);
            }
            ps.setInt(index, Math.min(Math.max(limit, 1), 500));
        }, this::mapLogRecord);
    }

    public Instant defaultFrom() {
        return Instant.now().minus(1, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);
    }

    public Instant defaultTo() {
        return Instant.now().truncatedTo(ChronoUnit.SECONDS);
    }

    private ErrorMetricPoint mapErrorMetricPoint(ResultSet rs, int rowNum) throws SQLException {
        return new ErrorMetricPoint(
                rs.getString("service"),
                rs.getString("window_start"),
                rs.getLong("error_count"),
                rs.getLong("request_count")
        );
    }

    private LatencyMetricPoint mapLatencyMetricPoint(ResultSet rs, int rowNum) throws SQLException {
        return new LatencyMetricPoint(
                rs.getString("service"),
                rs.getString("window_start"),
                rs.getDouble("p50_latency"),
                rs.getDouble("p95_latency"),
                rs.getDouble("p99_latency"),
                rs.getLong("request_count")
        );
    }

    private LogRecord mapLogRecord(ResultSet rs, int rowNum) throws SQLException {
        return new LogRecord(
                rs.getString("event_id"),
                rs.getString("timestamp"),
                rs.getString("service"),
                rs.getString("level"),
                rs.getString("message"),
                rs.getString("trace_id"),
                rs.getString("method"),
                rs.getString("path"),
                rs.getInt("status_code"),
                rs.getInt("latency_ms"),
                rs.getString("host")
        );
    }
}
