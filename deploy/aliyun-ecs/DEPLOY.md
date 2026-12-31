# 家记 (HomeLog) 部署到阿里云 ECS 指南

> 🚀 想要 main 分支推送后自动部署？见 [CI-CD.md](./CI-CD.md)（GitHub Actions → SSH → 本目录 deploy.sh，含失败自动回滚）。

本目录提供一套开箱即用的 Docker Compose 部署方案：

| 服务 | 镜像/构建 | 端口 | 说明 |
|---|---|---|---|
| mysql | mysql:8.0 | 仅内部 | 数据卷 `mysql-data` 持久化 |
| backend | `homelog-backend/Dockerfile`（prod profile） | 内部 10000 | Flyway 启动时自动建表 V1–V9 |
| frontend | `homelog-frontend/Dockerfile`（Nginx） | 对外 80 | 反代 `/api/` → `backend:10000` |

> ⚠️ 已修正仓库自带 `nginx.conf` 的一个坑：它把 API 反代到 `backend:8080`，
> 但 `application-prod.yml` 中后端监听 **10000**。本目录的 `nginx-prod.conf`
> 已改为 10000，并通过 volume 挂载覆盖镜像内默认配置。

---

## 一、ECS 选购建议

- **规格**：2 vCPU / 4 GiB 起步（MySQL + JVM + 构建都在这台机器上）。
  2 GiB 也能跑（JVM 已限制 `-Xmx384m`），但镜像构建会很慢，建议构建在本地/CI 完成后再拉镜像（见「六、进阶」）。
- **镜像**：Alibaba Cloud Linux 3 或 Ubuntu 22.04 64 位。
- **带宽**：按量或固定 3–5 Mbps 够用（家用照片类应用）。
- **磁盘**：40 GiB ESSD 起步。

## 二、安全组配置（控制台 → ECS → 安全组）

| 端口 | 授权对象 | 用途 |
|---|---|---|
| 22 | **仅你的办公/家庭 IP** | SSH |
| 80 | 0.0.0.0/0 | HTTP |
| 443 | 0.0.0.0/0 | HTTPS（以后配证书用） |

**不要**对公网开放 3306（MySQL）和 10000（后端）——compose 里它们本来就不对外发布。

> 域名说明：中国大陆地域的 ECS 绑定域名对外提供网站需要 **ICP 备案**。
> 直接用 `http://公网IP` 访问无需备案，但没有 HTTPS。

## 三、登录 ECS 安装 Docker

```bash
ssh root@<ECS公网IP>

# 安装 Docker（阿里云镜像源，国内速度快）
curl -fsSL https://mirrors.aliyun.com/docker-ce/linux/$(. /etc/os-release && echo $ID)/install.sh | bash -s -- --mirror Aliyun
systemctl enable --now docker

# 配置镜像加速（拉 mysql/node/maven 基础镜像更快）
mkdir -p /etc/docker
cat > /etc/docker/daemon.json <<'EOF'
{
  "registry-mirrors": ["https://docker.m.daocloud.io", "https://mirror.ccs.tencentyun.com"]
}
EOF
systemctl restart docker

# Docker Compose v2 一般随 docker-ce 安装；验证：
docker compose version
```

## 四、上传代码并启动

```bash
# 方式 A：git（推荐，仓库推到 GitHub/Gitee 后）
git clone <你的仓库地址> /opt/homelog && cd /opt/homelog

# 方式 B：本地打包上传（Windows PowerShell）
# scp -r D:\CodexWork\GitHubhomelog root@<ECS公网IP>:/opt/homelog

cd /opt/homelog/deploy/aliyun-ecs
cp .env.example .env
vi .env        # 填写 DB_ROOT_PASSWORD / JWT_SECRET / MAIL_* / FRONTEND_BASE_URL / CORS_ORIGINS

# 生成随机 JWT 密钥
# openssl rand -base64 48

docker compose up -d --build
```

首次构建约 5–15 分钟（Maven 拉依赖 + npm ci + vite build）。

## 五、验证

```bash
docker compose ps                       # 三个容器应为 running/healthy
docker compose logs -f backend          # 看到 Flyway 迁移成功、Started ... 即可
curl -I http://localhost/               # 200
curl http://localhost/api/common/health # 或浏览器打开 http://<公网IP> 注册账号
```

浏览器访问 `http://<ECS公网IP>` → 注册 → 登录 → 建家庭空间，即部署完成。

## 六、进阶

### 1. 本地构建、服务器只拉镜像（2 GiB 小内存机器推荐）
在本地（或 GitHub Actions）构建并推送到阿里云容器镜像服务 ACR，
ECS 上把 compose 里的 `build:` 换成 ACR 镜像地址后 `docker compose up -d`。

### 2. 域名 + HTTPS
- 域名解析到 ECS 公网 IP（大陆地域需先完成 ICP 备案）。
- 免费证书：阿里云「数字证书管理服务」有免费个人证书；
  或服务器上装 certbot 签 Let's Encrypt：
  ```bash
  #  frontend 容器外再套一层宿主机 nginx/caddy 做 443 终止，
  #  或直接把证书挂进 frontend 容器并改 nginx-prod.conf 监听 443。
  ```
- 配好后同步修改 `.env`：`FRONTEND_BASE_URL=https://你的域名`、`CORS_ORIGINS=https://你的域名`，然后 `docker compose up -d` 重建 frontend/backend。

### 3. 数据库备份（务必配置）
```bash
cat > /opt/homelog/backup-db.sh <<'EOF'
#!/bin/bash
docker exec homelog-mysql sh -c 'mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" homelog' | gzip > /root/backup/homelog-$(date +%F).sql.gz
find /root/backup -name 'homelog-*.sql.gz' -mtime +7 -delete
EOF
chmod +x /opt/homelog/backup-db.sh
(crontab -l 2>/dev/null; echo "0 3 * * * /opt/homelog/backup-db.sh") | crontab -
```

### 4. 更新发布
```bash
cd /opt/homelog && git pull
cd deploy/aliyun-ecs && docker compose up -d --build
```
数据在 `mysql-data` / `uploads` 两个 named volume 里，重建容器不会丢。

### 5. 用阿里云 RDS 替代容器 MySQL
把 compose 中 mysql 服务删掉，`DB_URL` 改为 RDS 内网地址即可（ECS 与 RDS 同地域走内网，免公网流量且更安全）。

## 七、常见问题

| 现象 | 原因/解决 |
|---|---|
| 页面能开但接口全 404 | 用了仓库自带 nginx.conf（反代 8080）。确认 frontend 挂载了本目录 `nginx-prod.conf` |
| backend 一直 restarting | `docker compose logs backend`；多为 DB_PASS 错误或 MySQL 未就绪（已用 healthcheck 规避） |
| 上传图片 413 | Nginx `client_max_body_size` 太小；本目录配置已是 50m |
| 邮件提醒报错 | `MAIL_PASSWORD` 必须是 QQ 邮箱**授权码**不是登录密码；不配邮件不影响主功能 |
| 构建太慢/OOM | 内存 < 3 GiB 时改用「六、1」的本地构建方案 |