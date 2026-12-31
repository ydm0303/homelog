# ============================================================================
# 部署脚本：GitHub Actions (deploy.yml) 通过 SSH 调用
# 功能：更新代码 → 构建镜像 → 重启容器 → 健康检查 → 失败自动回滚
# 位置：/opt/homelog/deploy/aliyun-ecs/deploy.sh（需 chmod +x，LF 换行）
# ============================================================================
set -euo pipefail

APP_DIR="/opt/homelog"
COMPOSE_DIR="$APP_DIR/deploy/aliyun-ecs"

log() { echo "$(date '+%F %T') [deploy] $*"; }

cd "$APP_DIR"

# ---------------------------------------------------------------------------
# 1. 记录当前版本，用于失败回滚
# ---------------------------------------------------------------------------
PREV_COMMIT=$(git rev-parse HEAD)
log "当前版本: $PREV_COMMIT"

# ---------------------------------------------------------------------------
# 2. 更新代码到 origin/main（国内 ECS 访问 GitHub 不稳定，最多重试 3 次）
# ---------------------------------------------------------------------------
FETCH_OK=false
for i in 1 2 3; do
    if git fetch origin main; then FETCH_OK=true; break; fi
    log "git fetch 第 $i 次失败，5 秒后重试..."
    sleep 5
done
if [ "$FETCH_OK" != true ]; then
    log "错误: git fetch 连续 3 次失败（GitHub 网络不可达），保持原版本运行"
    exit 1
fi
git reset --hard origin/main
NEW_COMMIT=$(git rev-parse HEAD)
log "代码已更新到: $NEW_COMMIT"

cd "$COMPOSE_DIR"

# ---------------------------------------------------------------------------
# 3. 构建并重启容器
#    注意：docker compose 先构建后替换，构建失败时旧容器仍在运行，服务不中断
# ---------------------------------------------------------------------------
if ! docker compose up -d --build --remove-orphans; then
    log "错误: 构建/启动失败，回滚到 $PREV_COMMIT"
    git reset --hard "$PREV_COMMIT"
    docker compose up -d --build --remove-orphans || true
    exit 1
fi

# ---------------------------------------------------------------------------
# 4. 健康检查：backend 容器 healthcheck（镜像内置）+ frontend HTTP 响应
# ---------------------------------------------------------------------------
wait_backend_healthy() {
    local i status
    for i in $(seq 1 36); do  # 最多等 3 分钟（healthcheck 间隔 30s + start-period 60s）
        status=$(docker inspect -f '{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}' homelog-backend 2>/dev/null || echo missing)
        case "$status" in
            healthy) return 0 ;;
            exited|dead|missing|unhealthy) return 1 ;;
        esac
        sleep 5
    done
    return 1
}

DEPLOY_OK=true
if ! wait_backend_healthy; then
    log "错误: backend 未能在 3 分钟内变为 healthy"
    DEPLOY_OK=false
fi
if ! curl -fsS -o /dev/null --max-time 10 http://127.0.0.1/; then
    log "错误: frontend Nginx (80) 无响应"
    DEPLOY_OK=false
fi

if [ "$DEPLOY_OK" != true ]; then
    log "健康检查失败，回滚代码并重建旧版本"
    git reset --hard "$PREV_COMMIT"
    docker compose up -d --build --remove-orphans || true
    exit 1
fi

# ---------------------------------------------------------------------------
# 5. 清理悬空镜像，防止反复构建撑爆磁盘（保留构建缓存以加速下次构建）
# ---------------------------------------------------------------------------
docker image prune -f >/dev/null 2>&1 || true

log "部署成功: $NEW_COMMIT"