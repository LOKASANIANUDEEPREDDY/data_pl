# Log & Metrics Data Pipeline

Docker-based ETL pipeline for application logs and metrics:

**Event Producer (Java)** → **Kafka** → **Spark Structured Streaming (Scala)** → **ClickHouse** → **Metrics API (Spring Boot)**

## Architecture

```
event-producer → Kafka (raw.logs) → spark-etl → ClickHouse → metrics-api
```

| Service | Port | Purpose |
|---------|------|---------|
| Kafka | 9092 | Event ingestion |
| ClickHouse | 8123, 9000 | Analytics storage |
| Spark Master UI | 8081 | Spark cluster UI |
| Metrics API | 8080 | REST query layer |

## Prerequisites

- Docker Desktop with **8 GB+ RAM** allocated
- ~6 GB disk for images and volumes

## Quick start

```bash
docker compose up --build
```

Or use the helper script:

```bash
chmod +x scripts/*.sh
./scripts/seed-events.sh
```

Wait ~60–90 seconds for Spark to start consuming events and writing to ClickHouse.

## Example API calls

```bash
# Health check
curl http://localhost:8080/health

# Services with recent activity
curl http://localhost:8080/metrics/services

# Error counts by 1-minute window
curl 'http://localhost:8080/metrics/errors?service=auth-api'

# Latency percentiles (p50/p95/p99)
curl 'http://localhost:8080/metrics/latency?service=auth-api'

# Recent raw logs
curl 'http://localhost:8080/logs?service=auth-api&level=ERROR&limit=10'
```

Optional time range (ISO-8601):

```bash
curl 'http://localhost:8080/metrics/latency?service=auth-api&from=2026-06-20T10:00:00Z&to=2026-06-20T12:00:00Z'
```

## Event schema

Events are published as JSON on the `raw.logs` Kafka topic:

```json
{
  "event_id": "uuid",
  "timestamp": "2026-06-20T12:00:00Z",
  "service": "auth-api",
  "level": "ERROR",
  "message": "Authentication failed for auth-api",
  "trace_id": "abc123",
  "method": "POST",
  "path": "/login",
  "status_code": 401,
  "latency_ms": 142,
  "host": "prod-us-1"
}
```

## Configuration

| Variable | Default | Service |
|----------|---------|---------|
| `KAFKA_BOOTSTRAP` | `kafka:9092` | producer, spark-etl |
| `KAFKA_TOPIC` | `raw.logs` | producer, spark-etl |
| `EVENTS_PER_SEC` | `5` | event-producer |
| `CLICKHOUSE_JDBC_URL` | `jdbc:clickhouse://clickhouse:8123/logs` | spark-etl, metrics-api |

## Project layout

```
├── docker-compose.yml
├── docker/
│   ├── clickhouse/init.sql
│   └── spark/                  # Spark ETL image + entrypoint
├── services/
│   ├── event-producer/         # Java Kafka producer
│   ├── spark-etl/              # Scala Spark streaming job
│   └── metrics-api/            # Spring Boot REST API
└── scripts/
    ├── seed-events.sh
    └── run-etl-once.sh
```

## Local development (without Docker)

Build individual services:

```bash
# Event producer
cd services/event-producer && mvn package

# Spark ETL
cd services/spark-etl && sbt assembly

# Metrics API
cd services/metrics-api && mvn package
```

## Troubleshooting

- **No data in API:** Spark ETL needs ~1 minute after startup. Check logs: `docker compose logs spark-etl`
- **Out of memory:** Increase Docker Desktop memory or reduce `EVENTS_PER_SEC`
- **Restart ETL job:** `./scripts/run-etl-once.sh`

## Phase 2 ideas

- Grafana dashboards
- Schema Registry (Avro)
- Airflow batch backfills
- Real log shippers (Fluent Bit → Kafka)
