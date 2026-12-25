#!/usr/bin/env bash
# 手动回滚到上一次成功部署的镜像（sparklink:previous）。
set -euo pipefail
cd "$(dirname "$0")/.."

if ! docker image inspect sparklink:previous >/dev/null 2>&1; then
  echo "未找到上一版本镜像 sparklink:previous，无法回滚。" >&2
  exit 1
fi

echo "==> 将 sparklink:previous 重新标记为 sparklink:local"
docker tag sparklink:previous sparklink:local

echo "==> 使用上一版本镜像重建应用容器（保留 MySQL 数据卷）"
docker compose up -d --no-build --force-recreate app

for _ in $(seq 1 20); do
  if curl -fsS --max-time 5 http://127.0.0.1:8080/health; then
    echo
    echo "回滚完成，健康检查通过。"
    exit 0
  fi
  sleep 3
done

echo "回滚后健康检查仍未通过，请查看 docker compose logs app。" >&2
exit 1
