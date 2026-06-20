#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${ROOT_DIR}"

echo "Starting pipeline stack..."
docker compose up -d --build

echo "Waiting for metrics API..."
for _ in $(seq 1 30); do
  if curl -sf http://localhost:8080/health >/dev/null; then
    echo "Metrics API is ready."
    break
  fi
  sleep 2
done

echo "Pipeline is running. Example queries:"
echo "  curl http://localhost:8080/health"
echo "  curl http://localhost:8080/metrics/services"
echo "  curl 'http://localhost:8080/metrics/latency?service=auth-api'"
echo "  curl 'http://localhost:8080/logs?service=auth-api&limit=10'"
