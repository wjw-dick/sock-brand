#!/usr/bin/env bash
#
# 每日备份 MySQL（docker compose 中的 mysql 服务），保留 7 份；
# 每周一另存一份周备份，保留 4 份。
#
# 使用：
#   chmod +x backup.sh
#   ./backup.sh                # 默认输出到 deploy/backups
#   ./backup.sh /data/backup   # 指定备份目录
#
# 建议 crontab（每天 02:00）：
#   0 2 * * * /opt/sock-brand/deploy/backup.sh >> /var/log/sock-brand-backup.log 2>&1
#
# 恢复（在 deploy 目录执行）：
#   docker compose -f docker-compose.yml stop backend
#   gunzip -c backups/sockbrand-20261121-020000.sql.gz \
#     | docker compose -f docker-compose.yml exec -T mysql \
#         sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" sockbrand'
#   docker compose -f docker-compose.yml start backend
#
# 备份使用容器内的 MYSQL_ROOT_PASSWORD，宿主机无需保存数据库密码。

set -euo pipefail

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKUP_DIR="${1:-$DIR/backups}"
COMPOSE_FILE="$DIR/docker-compose.yml"
ENV_FILE="$DIR/.env"

DB_NAME="sockbrand"
if [ -f "$ENV_FILE" ]; then
    value="$(grep -E '^[[:space:]]*DB_NAME[[:space:]]*=' "$ENV_FILE" | head -n 1 | cut -d= -f2- | sed -e 's/^[[:space:]]*//' -e 's/[[:space:]]*$//' -e 's/^"//' -e 's/"$//' || true)"
    if [ -n "${value:-}" ]; then
        DB_NAME="$value"
    fi
fi
DB_NAME="${DB_NAME_OVERRIDE:-$DB_NAME}"

mkdir -p "$BACKUP_DIR"

COMPOSE=(docker compose -f "$COMPOSE_FILE")
if [ -f "$ENV_FILE" ]; then
    COMPOSE+=(--env-file "$ENV_FILE")
fi

STAMP="$(date +%Y%m%d-%H%M%S)"
FILE="$BACKUP_DIR/sockbrand-$STAMP.sql.gz"

echo "[backup] 开始备份 $DB_NAME → $FILE"
set +e
"${COMPOSE[@]}" exec -T mysql sh -c \
    "exec mysqldump -uroot -p\"\$MYSQL_ROOT_PASSWORD\" --single-transaction --quick --routines --triggers --databases $DB_NAME" \
    | gzip -9 > "$FILE"
status=${PIPESTATUS[0]}
set -e

if [ "$status" -ne 0 ] || [ ! -s "$FILE" ]; then
    rm -f "$FILE"
    echo "[backup] 失败（mysqldump exit=$status）" >&2
    exit 1
fi
echo "[backup] 完成：$FILE"

# 每日备份保留 7 天
find "$BACKUP_DIR" -maxdepth 1 -type f -name 'sockbrand-*.sql.gz' -mtime +7 -print -delete

# 每周一保存周备份，保留最近 4 份
if [ "$(date +%u)" = "1" ]; then
    WEEKLY="$BACKUP_DIR/weekly-sockbrand-$(date +%Y%V).sql.gz"
    cp -f "$FILE" "$WEEKLY"
    echo "[backup] 已生成周备份：$WEEKLY"
    ls -1t "$BACKUP_DIR"/weekly-sockbrand-*.sql.gz 2>/dev/null | tail -n +5 | xargs -r rm -f
fi

echo "[backup] 全部完成"
