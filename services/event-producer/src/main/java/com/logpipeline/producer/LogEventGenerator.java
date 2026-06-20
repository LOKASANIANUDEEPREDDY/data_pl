package com.logpipeline.producer;

import java.time.Instant;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class LogEventGenerator {

    private static final List<String> SERVICES = List.of(
            "auth-api",
            "orders-api",
            "payments-api",
            "inventory-api",
            "notifications-api"
    );

    private static final List<String> LEVELS = List.of("INFO", "WARN", "ERROR");
    private static final List<String> HOSTS = List.of("prod-us-1", "prod-us-2", "prod-eu-1");
    private static final List<String> METHODS = List.of("GET", "POST", "PUT", "DELETE");

    private final Random random = new Random();

    public LogEvent nextEvent() {
        String service = SERVICES.get(random.nextInt(SERVICES.size()));
        String level = pickLevel();
        int statusCode = pickStatusCode(level);
        int latencyMs = pickLatency(statusCode);

        return new LogEvent(
                UUID.randomUUID().toString(),
                Instant.now(),
                service,
                level,
                pickMessage(service, level, statusCode),
                UUID.randomUUID().toString().replace("-", "").substring(0, 12),
                METHODS.get(random.nextInt(METHODS.size())),
                pickPath(service),
                statusCode,
                latencyMs,
                HOSTS.get(random.nextInt(HOSTS.size()))
        );
    }

    private String pickLevel() {
        double roll = random.nextDouble();
        if (roll < 0.75) {
            return "INFO";
        }
        if (roll < 0.92) {
            return "WARN";
        }
        return "ERROR";
    }

    private int pickStatusCode(String level) {
        return switch (level) {
            case "ERROR" -> List.of(401, 403, 404, 500, 502, 503).get(random.nextInt(6));
            case "WARN" -> List.of(200, 201, 204, 429).get(random.nextInt(4));
            default -> List.of(200, 201, 204).get(random.nextInt(3));
        };
    }

    private int pickLatency(int statusCode) {
        int base = ThreadLocalRandom.current().nextInt(20, 400);
        if (statusCode >= 500) {
            return base + ThreadLocalRandom.current().nextInt(200, 1200);
        }
        if (statusCode == 429) {
            return base + ThreadLocalRandom.current().nextInt(100, 600);
        }
        return base;
    }

    private String pickPath(String service) {
        return switch (service) {
            case "auth-api" -> List.of("/login", "/logout", "/token/refresh", "/users/me").get(random.nextInt(4));
            case "orders-api" -> List.of("/orders", "/orders/" + random.nextInt(1000), "/orders/search").get(random.nextInt(3));
            case "payments-api" -> List.of("/payments/charge", "/payments/refund", "/payments/status").get(random.nextInt(3));
            case "inventory-api" -> List.of("/inventory", "/inventory/reserve", "/inventory/release").get(random.nextInt(3));
            default -> List.of("/notify/email", "/notify/sms", "/notify/push").get(random.nextInt(3));
        };
    }

    private String pickMessage(String service, String level, int statusCode) {
        if ("ERROR".equals(level)) {
            return switch (statusCode) {
                case 401 -> "Authentication failed for " + service;
                case 403 -> "Forbidden access on " + service;
                case 404 -> "Resource not found in " + service;
                case 502, 503 -> "Upstream dependency unavailable for " + service;
                default -> "Unhandled server error in " + service;
            };
        }
        if ("WARN".equals(level)) {
            return statusCode == 429
                    ? "Rate limit threshold exceeded for " + service
                    : "Slow dependency response in " + service;
        }
        return "Request handled successfully by " + service;
    }
}
