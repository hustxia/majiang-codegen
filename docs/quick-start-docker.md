# Docker 一键快速开始

本文描述如何用 `docker compose up` 一条命令把 codegen-server（后端 + MySQL 8）完整跑起来。
默认配置遵循最小暴露原则：端口只绑定回环 `127.0.0.1`，且不内置任何数据库口令、JWT 密钥或管理员密码（Issue #11）。

## 前置条件

- Docker 20.10+ 与 Docker Compose v2（`docker compose version` 能跑通即可）
- 构建期需联网拉取 Maven 依赖（国内网络慢可在 `Dockerfile` 中启用阿里云镜像，见其注释）
- 首次构建约需几分钟（取决于网络与是否命中依赖缓存）

## 一条命令启动

在仓库根目录执行：

```bash
cp .env.example .env
# 生成并填入随机口令与密钥（不要把 .env 提交到仓库）
# Linux / macOS / Git Bash：
sed -i "s|^DB_PASSWORD=.*|DB_PASSWORD=$(openssl rand -base64 24)|" .env
sed -i "s|^JWT_SECRET=.*|JWT_SECRET=$(openssl rand -hex 32)|" .env
# Windows 用户可手工编辑 .env，分别填入随机长串

docker compose up -d --build
```

> `DB_PASSWORD` 与 `JWT_SECRET` **没有出厂默认值**：任一缺失或为空时 `docker compose` 会立即
> 报错退出并提示生成方式；后端启动时也会拒绝空白、过短（<32 字节）或历史公开默认 JWT 密钥。

启动过程说明：

1. `mysql8` 容器先启动，首次初始化时自动按 `001` ~ `033` 的顺序执行
   `scripts/docker/init/` 下的建表与种子脚本（由 `scripts/docker/build_init_sql.py`
   按**数字版本序**生成，避免了字典序 `V9.15 < V9.2` 的坑）。
2. `codegen-server` 通过 `depends_on: condition: service_healthy` 等 MySQL 健康检查
   通过后才启动；首次启动会把 `admin` 的未知明文种子哈希替换为一次性随机口令。
3. 平台自身健康检查端点为 `/actuator/health`（已在鉴权白名单内，无需 token）。

## 访问地址与端口绑定

| 内容 | 地址 |
| --- | --- |
| 后端服务 | http://localhost:8120 |
| 健康检查 | http://localhost:8120/actuator/health |
| 接口文档（Swagger） | http://localhost:8120/swagger-ui.html |

`docker-compose.yml` 默认把 3306 / 8120 绑定在 `127.0.0.1`，不对 `0.0.0.0` 开放。
需要改宿主机端口或显式对外发布时，在 `.env` 中设置：

| 变量 | 默认值 | 说明 |
| --- | --- | --- |
| `MYSQL_BIND_HOST` | `127.0.0.1` | MySQL 宿主机绑定地址；改为 `0.0.0.0` 前请确认网络安全边界 |
| `SERVER_BIND_HOST` | `127.0.0.1` | 后端宿主机绑定地址 |
| `MYSQL_HOST_PORT` | `3306` | MySQL 宿主机端口（被占用可改 13306，并同步改 `SPRING_DATASOURCE_URL`） |
| `SERVER_HOST_PORT` | `8120` | 后端宿主机端口 |

## 默认账号（一次性随机口令）

| 字段 | 值 |
| --- | --- |
| 用户名 | `admin` |
| 密码 | **无公开默认值**；首次启动时生成 16 位一次性随机口令并打印到 `codegen-server` 日志 |

查看一次性初始口令：

```bash
docker compose logs codegen-server | grep -A3 "一次性随机口令"
```

`docs/sql/V1.0__init.sql` 只写入明文未知的哨兵 BCrypt 哈希；`SecurityBootstrapRunner`
检测到哨兵哈希或旧版公开的 `admin/admin123` 哈希时，会用条件更新将其替换为随机口令
并只打印一次。已自行改密的部署不会被覆盖。请首次登录后立即修改密码。

## 常用运维命令

```bash
# 查看整体状态（health 字段）
docker compose ps

# 跟踪日志
docker compose logs -f codegen-server

# 重启平台（不重建镜像）
docker compose restart codegen-server

# 重新编译部署最新代码
docker compose up -d --build

# 停止（保留数据卷，数据库不丢）
docker compose down

# 彻底重置（删除数据库数据卷，下次启动重新导库并重新生成一次性口令）
docker compose down -v
```

数据库宿主机直连（用 `.env` 中的 `DB_PASSWORD`）：

```bash
mysql -h127.0.0.1 -uroot -p"$DB_PASSWORD" gen_platform
```

## 环境变量

支持在 `docker compose up` 前用 `.env` 文件或环境变量覆盖：

| 变量 | 默认值 | 说明 |
| --- | --- | --- |
| `DB_USERNAME` | `root` | 平台连接 MySQL 的用户名 |
| `DB_PASSWORD` | **无** | 必填，MySQL root 口令与平台连接口令共用；建议 `openssl rand -base64 24` |
| `JWT_SECRET` | **无** | 必填，≥32 字符随机串（建议 `openssl rand -hex 32`），否则拒绝启动 |
| `JWT_EXPIRE_HOURS` | `24` | token 有效期 |

其余可覆盖项见 `src/main/resources/application.yml`（`SPRINGDOC_*`、`DOC_*`、
`GEN_OUTPUT_*`、`MONITOR_SAMPLE_*` 等），全部通过 Spring Boot 标准环境变量绑定生效。

## AI 配置说明

`gen.pipeline.ai.enabled` 默认 `false`：不配置 AI 时流水线自动降级为
「手动粘贴 DDL」，其余功能不受影响。需要启用时，通过环境变量
`GEN_PIPELINE_AI_ENABLED=true` 等标准绑定方式注入 `base-url / api-key / model`，
不要把密钥写进镜像。

## 与 H2 模式的差异（占位）

> TODO：本仓库暂无 H2 内嵌模式分支，此处预留说明位——待 H2 模式落地后补充
> 两者的建库方式、数据持久化位置与兼容性差异。

## 已知注意事项

- `.env` 已加入 `.gitignore`，不要提交；`application-local.yml`（本机 AI 配置）
  已通过 `.dockerignore` 排除，不会打进镜像；该文件缺失时 `local` profile 静默跳过。
- 代码生成产物写盘路径默认相对工作目录，容器内挂载在 `codegen_output` 卷；
  流水线打包/部署功能依赖容器内 java/maven/npm，目前仅保证平台核心功能可用。
- 首次启动 MySQL 初始化约需 30~60 秒（33 个脚本顺序导入），期间平台会等待。
