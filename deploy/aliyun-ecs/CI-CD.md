# 家记 (HomeLog) CI/CD：main 分支自动部署到阿里云 ECS

## 方案架构

```
GitHub push main（后端/前端/deploy 文件变动）
        │
        ▼
GitHub Actions (.github/workflows/deploy.yml)
        │  SSH（密钥认证）
        ▼
ECS 执行 deploy/aliyun-ecs/deploy.sh
        │
        ├─ 1. git fetch + reset --hard origin/main   （记录旧版本号）
        ├─ 2. docker compose up -d --build           （构建失败→旧容器继续跑）
        ├─ 3. 健康检查：backend healthcheck + frontend HTTP
        ├─ 4. 任一失败 → git reset 回旧版本并重建     （自动回滚）
        └─ 5. docker image prune 清理悬空镜像
```

**为什么选「SSH + ECS 上构建」而不是「CI 构建镜像推仓库」？**
国内 ECS 拉 GHCR/Docker Hub 镜像不稳定，ACR 又要多一套凭证管理；
本方案零额外组件、2C4G 的 ECS 完全可承受（首次构建 5–15 分钟，之后有 Docker 层缓存，通常 1–3 分钟）。
小内存机器的镜像仓库方案见文末「方案 B」。

---

## 一、一次性设置（约 10 分钟）

### 1. ECS 上准备仓库和入站密钥

> 本仓库（ydm0303/homelog）是**公开仓库**，ECS 拉代码用匿名 HTTPS 即可，**不需要 Deploy Key**。

```bash
ssh <用户>@<ECS公网IP>

# ---- 入站密钥：让 GitHub Actions 能 SSH 进 ECS ----
# 可直接复用本地已有密钥（其公钥已在 ECS authorized_keys 中），
# 或新建专用密钥：
ssh-keygen -t ed25519 -N '' -f /root/.ssh/github_deploy -C "github-actions"
cat /root/.ssh/github_deploy.pub >> /root/.ssh/authorized_keys
# 私钥内容（含 BEGIN/END 行）粘到 GitHub Secrets 的 ECS_SSH_KEY

# ---- 克隆仓库（公开仓库，匿名即可；国内网络不稳可多试几次）----
sudo mkdir -p /opt/homelog && sudo chown $(whoami) /opt/homelog
git clone https://github.com/ydm0303/homelog.git /opt/homelog
cd /opt/homelog/deploy/aliyun-ecs
cp .env.example .env && vi .env    # 填写数据库密码、JWT_SECRET 等（同 DEPLOY.md）

# ---- 首次启动 + 脚本可执行权限 ----
chmod +x deploy.sh
docker compose build backend && docker compose build frontend   # 小内存机器分开构建防 OOM
docker compose up -d
```

> 国内 ECS 访问 GitHub 不稳定：deploy.sh 已内置 fetch 重试；手动克隆失败时多试几次即可。
> 如果仓库将来转为私有，需再加只读 Deploy Key 或 PAT（见 git 文档）。

### 2. GitHub 仓库配置 Secrets

仓库 → Settings → Secrets and variables → Actions → New repository secret：

| Secret | 值 |
|---|---|
| `ECS_HOST` | ECS 公网 IP |
| `ECS_USER` | SSH 用户名（如 `root`） |
| `ECS_SSH_KEY` | 密钥对 A 的**私钥**全文（`cat /root/.ssh/github_deploy`，含 BEGIN/END 行） |

> SSH 端口不是 22 的话，改 `deploy.yml` 里的 `port: 22`。
> 安全组记得放行 22（建议限 IP）/80/443。

### 3. 验证流水线

1. 随便改一个后端文件推送到 main（或 Actions 页面 → Deploy to ECS → Run workflow 手动触发）。
2. 观察 Actions 日志出现 `部署成功: <commit>`。
3. 浏览器访问 `http://<ECS公网IP>` 确认新版本生效。

之后每次 push main 且改动涉及 `homelog-backend/**`、`homelog-frontend/**`、`deploy/**` 时自动部署；
只改文档/README 不会触发（paths 过滤）。

---

## 二、机制说明

| 设计点 | 行为 |
|---|---|
| 触发过滤 | 仅 main 分支 + 相关路径变动；`workflow_dispatch` 支持手动部署 |
| 并发控制 | `concurrency: deploy-production`，部署串行排队，**不会**取消进行中的部署 |
| 构建失败 | `docker compose` 先构建后替换，构建失败时旧容器继续运行，服务不中断；代码自动回滚 |
| 健康检查失败 | backend 3 分钟内未 healthy 或 frontend 无响应 → 代码回滚 + 重建旧版本 |
| 磁盘保护 | 每次部署后 `docker image prune -f` 清理悬空镜像（保留构建缓存加速下次构建） |
| 数据安全 | MySQL 数据在 named volume `mysql-data`，上传文件在 `uploads`，重建容器不丢数据 |

## 三、故障排查

| 现象 | 处理 |
|---|---|
| Actions 报 SSH 连接失败 | 检查 `ECS_HOST/USER/KEY`；确认公钥已进 `authorized_keys`；安全组 22 端口 |
| 脚本报 `Permission denied (publickey)` on git fetch | 密钥对 B 的 Deploy Key 没加，或 `/root/.ssh/config` 未指定 IdentityFile |
| 脚本报 `bad interpreter` | `deploy.sh` 被转成 CRLF；`dos2unix deploy.sh`（仓库已加 `.gitattributes` 强制 LF） |
| 部署成功但页面还是旧版 | 浏览器强刷（Ctrl+F5）；前端静态资源有 1 年缓存，但 index.html 不缓存，正常刷新即可 |
| 构建太慢 | ECS 内存 ≥ 3 GiB 即可；更小内存见方案 B |

## 四、方案 B（进阶）：CI 构建镜像 → 推 ACR → ECS 只拉取

适合 ECS 内存 < 3 GiB 或想进一步缩短部署时间的场景：

1. 开通阿里云容器镜像服务 ACR 个人版（免费），建命名空间 `homelog`，创建「访问凭证」固定密码。
2. `deploy.yml` 改为两个 job：
   - `build-push`：runner 上 `docker build` 后端/前端镜像，tag 为 `registry.cn-hangzhou.aliyuncs.com/<namespace>/homelog-backend:${{ github.sha }}` 和 `:latest`，`docker push`。
   - `deploy`：SSH 到 ECS 执行 `docker compose pull && docker compose up -d`（compose 里把 `build:` 换成 ACR 镜像地址）。
3. Secrets 增加 `ACR_USER`、`ACR_PASSWORD`。

代价：多维护一套 ACR 凭证和 compose 镜像地址；收益：ECS 上部署秒级完成、零构建负载。
当前项目规模下方案 A 完全够用，建议先跑通 A 再考虑 B。