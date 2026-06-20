#!/bin/bash
set -euo pipefail

SPARK_MASTER_URL="${SPARK_MASTER_URL:-spark://spark-master:7077}"
KAFKA_BOOTSTRAP="${KAFKA_BOOTSTRAP:-kafka:9092}"
KAFKA_TOPIC="${KAFKA_TOPIC:-raw.logs}"
CLICKHOUSE_HOST="${CLICKHOUSE_HOST:-clickhouse}"
CLICKHOUSE_PORT="${CLICKHOUSE_PORT:-8123}"
CLICKHOUSE_JDBC_URL="${CLICKHOUSE_JDBC_URL:-jdbc:clickhouse://clickhouse:8123/logs}"
CLICKHOUSE_USER="${CLICKHOUSE_USER:-default}"
CLICKHOUSE_PASSWORD="${CLICKHOUSE_PASSWORD:-}"

wait_for() {
  local host="$1"
  local port="$2"
  local name="$3"
  echo "Waiting for ${name} at ${host}:${port}..."
  for _ in $(seq 1 60); do
    if nc -z "${host}" "${port}"; then
      echo "${name} is ready."
      return 0
    fi
    sleep 2
  done
  echo "Timed out waiting for ${name}."
  exit 1
}

wait_for kafka 9092 "Kafka"
wait_for "${CLICKHOUSE_HOST}" "${CLICKHOUSE_PORT}" "ClickHouse"

export KAFKA_BOOTSTRAP KAFKA_TOPIC CLICKHOUSE_JDBC_URL CLICKHOUSE_USER CLICKHOUSE_PASSWORD

echo "Submitting log-metrics ETL job to ${SPARK_MASTER_URL}..."
exec /opt/spark/bin/spark-submit \
  --master "${SPARK_MASTER_URL}" \
  --deploy-mode client \
  --driver-memory 1g \
  --executor-memory 1g \
  --conf spark.sql.shuffle.partitions=4 \
  --class com.logpipeline.etl.LogMetricsEtlJob \
  /opt/spark/jars/log-metrics-etl.jar
