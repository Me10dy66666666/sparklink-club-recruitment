#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

if [[ ! -f .env ]]; then
  echo "未找到 .env，请先执行：cp .env.example .env 并修改其中的数据库口令。" >&2
  exit 1
fi

echo "==> 构建并启动容器（MySQL + 应用）"
docker compose up -d --build --remove-orphans

echo "==> 等待 /health 就绪"
for _ in $(seq 1 40); do
  if curl -fsS --max-time 5 http://127.0.0.1:8080/health; then
    echo
    echo "部署成功：http://localhost:8080"
    exit 0
  fi
  sleep 3
done

echo "健康检查超时，输出应用日志：" >&2
docker compose logs --tail=100 app >&2
exit 1
