#!/usr/bin/env bash
set -euo pipefail
BASE_URL="${1:-http://127.0.0.1:8080}"

echo "==> Health check: ${BASE_URL}/health"
curl -fsS --max-time 8 "${BASE_URL}/health"
echo

echo "==> Public clubs API"
curl -fsS --max-time 8 "${BASE_URL}/api/clubs" | head -c 240
echo

echo "==> Ask agent (fallback path)"
curl -fsS --max-time 20 -c /tmp/sparklink-smoke.cookie "${BASE_URL}/api/auth/csrf" > /tmp/sparklink-smoke-csrf.json
TOKEN=$(python -c "import json;print(json.load(open('/tmp/sparklink-smoke-csrf.json'))['token'])")
curl -fsS --max-time 20 -b /tmp/sparklink-smoke.cookie -H "X-XSRF-TOKEN: ${TOKEN}" -H "Content-Type: application/json" \
  -d '{"message":"最近哪些招新快截止了？"}' "${BASE_URL}/api/ai/ask"
echo
echo "==> Smoke test passed"
