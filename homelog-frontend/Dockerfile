# ============================================================================
# 前端 Dockerfile - Vue 3 + Vite + Nginx
# ============================================================================

# 构建阶段
FROM node:20-alpine AS builder

WORKDIR /app

# 复制 lockfile 并安装依赖（npm ci 保证与 package-lock.json 严格一致）
# .npmrc 指定 npmmirror 国内镜像加速
COPY package.json package-lock.json .npmrc ./
RUN npm ci

# 复制源码并构建
COPY . .
RUN npm run build

# 运行阶段 - Nginx
FROM nginx:alpine

# 复制构建产物
COPY --from=builder /app/dist /usr/share/nginx/html

# 复制 Nginx 配置
COPY nginx.conf /etc/nginx/conf.d/default.conf

# 暴露端口
EXPOSE 80

# 健康检查（用 127.0.0.1 而非 localhost：容器内 localhost 可能解析到 IPv6 ::1，
# 而 nginx 默认只监听 IPv4，导致 Connection refused 误报 unhealthy）
HEALTHCHECK --interval=30s --timeout=10s --start-period=10s --retries=3 \
    CMD wget -q --spider http://127.0.0.1/ || exit 1

# 启动 Nginx
CMD ["nginx", "-g", "daemon off;"]
