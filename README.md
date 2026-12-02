# BSCM（拾光美食）

基于 Vue 3 + Vite、Spring Boot 和 MySQL 的美食推荐项目，包含附近店铺、菜单、登录注册、收藏、社区笔记和 AI 问答。

## 选择启动方式

| 方式 | 适用场景 | 启动后访问 |
| --- | --- | --- |
| Docker 一次启动（推荐） | 快速运行完整项目 | http://localhost:8080 |
| 本地分别启动 | 修改和调试前后端代码 | http://localhost:5173 |

以下命令使用 Windows PowerShell。每种方式都从**项目根目录**开始执行，也就是包含 `docker-compose.yml`、`backend` 和 `frontend` 的目录。两种方式任选一种即可。

## 方式一：Docker 启动完整项目

### 1. 准备环境

安装并启动 Docker Desktop，使用 Linux 容器，确认以下命令可用：

```powershell
docker --version
docker compose version
```

本方式会在容器中安装依赖、构建前端和后端，并启动 MySQL 8.4；本机无需另外安装 Java、Node.js、Maven 或 MySQL。首次启动需要联网下载镜像和依赖。

### 2. 准备配置

在项目根目录执行。已有 `.env` 时会保留原配置：

```powershell
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
```

用编辑器打开根目录 `.env`，检查这些配置：

| 配置项 | 用途 |
| --- | --- |
| `DB_PASSWORD` | 容器中 `bscm` 数据库用户的密码，Compose 会同时传给数据库和后端 |
| `MYSQL_ROOT_PASSWORD` | 容器中 MySQL 的 root 密码 |
| `MYSQL_PORT` | 数据库映射到本机的端口，默认 `3306` |
| `APP_PORT` | 网站映射到本机的端口，默认 `8080` |
| `JWT_SECRET` | 登录签名密钥，替换为至少 32 个字符的随机字符串 |
| `AMAP_WEB_SERVICE_KEY` | 高德 Web 服务 Key，用于后端附近店铺搜索 |
| `AI_API_KEY` | AI 服务 Key，用于 AI 问答 |

地图和 AI Key 可以先留空，不影响项目启动；附近搜索失败时页面会尝试展示数据库中的店铺。地图和 AI 的完整配置见后文。

### 3. 构建并启动

在项目根目录执行：

```powershell
docker compose up -d --build
docker compose ps
docker compose logs -f app
```

等待后端日志出现 `Started BscmApplication`，再打开 [http://localhost:8080](http://localhost:8080)。`Ctrl+C` 只退出日志查看，容器仍会继续运行。

Docker 会先等待数据库健康，再启动应用。首次启动空数据库时，Flyway 会自动创建表并导入初始数据，无需手动执行 SQL。前端会被打包到后端 JAR 中，因此此方式无需再执行 `npm run dev`。

### 4. 确认启动成功

在 PowerShell 中执行：

```powershell
Invoke-RestMethod 'http://localhost:8080/api/recommendations/shops'
```

返回结果的 `success` 为 `True`，说明后端可以正常查询数据库。该接口无需登录，也不依赖地图或 AI Key。若修改了 `APP_PORT`，访问地址和检查命令中的端口也要相应修改。

页面右上角可以注册新账号，再登录使用收藏、发布笔记和 AI 等功能。

### 5. 日常启动、停止和更新

以下命令都在项目根目录执行：

```powershell
# 再次启动
docker compose up -d

# 查看后端或数据库日志
docker compose logs -f app
docker compose logs -f db

# 修改代码或前端环境配置后重新构建
docker compose up -d --build

# 停止并移除容器，保留数据库数据
docker compose down
```

数据库数据保存在 Compose 的 `bscm_mysql_data` 数据卷中，实际卷名通常带有项目名前缀。不要给停止命令添加 `-v`，否则会删除数据库数据。

## 方式二：本地开发启动

### 1. 准备环境

| 工具 | 版本要求 |
| --- | --- |
| JDK | 21，并正确配置 `JAVA_HOME` |
| Node.js / npm | 推荐 Node.js 22.12+；当前前端依赖支持 `^20.19.0` 或 `>=22.12.0` |
| MySQL | 推荐 8.4；初始化脚本使用 MySQL 8 的排序规则，不支持 MySQL 5.7 |
| Maven | 无需单独安装，后端自带 Maven Wrapper |

检查 Java、Node.js 和 npm：

```powershell
java -version
node --version
npm --version
```

### 2. 启动 MySQL 并创建数据库

先启动本机 MySQL 服务，然后登录（若 MySQL 未加入 PATH，可使用数据库管理工具执行同样的 SQL）：

```powershell
mysql -u root -p
```

输入 MySQL 密码，执行：

```sql
CREATE DATABASE IF NOT EXISTS bscm
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
EXIT;
```

只需要创建数据库，无需手动创建表或导入 SQL。首次启动后端时，Flyway 会自动执行 `backend/src/main/resources/db/migration` 下的迁移脚本，创建表并导入项目自带的初始数据。

已有数据库会按当前配置以 V2 为基线，并执行后续迁移，不会重新执行 V1、V2。首次运行建议使用空数据库；复用旧库时，需要确保其结构已对应 V2。

### 3. 启动后端

打开第一个 PowerShell 窗口，从项目根目录执行；将示例密码替换为本机 MySQL 的实际密码：

```powershell
Set-Location .\backend

$env:DB_URL = 'jdbc:mysql://localhost:3306/bscm?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true'
$env:DB_USERNAME = 'root'
$env:DB_PASSWORD = '替换为你的 MySQL 密码'
$env:JWT_SECRET = 'replace-with-a-random-secret-at-least-32-characters'

.\mvnw.cmd spring-boot:run
```

等待日志出现 `Started BscmApplication`。后端默认运行在 `http://localhost:8080`。第一次运行 Wrapper 会下载 Maven 和项目依赖，需要联网。

**本地运行后端不会自动读取根目录 `.env`。** 上面的环境变量只在当前 PowerShell 窗口生效；换窗口或使用 IDE 启动时，需要重新设置相同配置。若使用非默认 MySQL 端口，也要修改 `DB_URL`。

### 4. 启动前端

保持后端窗口运行，打开第二个 PowerShell 窗口，从项目根目录执行：

```powershell
Set-Location .\frontend
npm ci
npm run dev
```

浏览器打开 [http://localhost:5173](http://localhost:5173)，以终端实际显示的地址为准。前端会将 `/api` 请求代理到 `http://localhost:8080`。

本地开发请从 `5173` 访问前端。只启动后端不会自动构建 Vue 页面；Docker 方式才会自动打包并提供最新前端。

前后端窗口分别按 `Ctrl+C` 即可停止。再次启动时，重复后端环境变量设置与启动命令；前端执行 `npm run dev` 即可。首次安装或依赖锁文件变化时，再执行 `npm ci`。

可在第三个窗口运行前文的 `Invoke-RestMethod` 命令，检查后端和数据库是否正常。

## 配置地图与 AI（可选）

### 高德地图

前后端使用不同类型的高德 Key：

| 配置位置 | 变量 | 高德平台类型 / 用途 |
| --- | --- | --- |
| 后端环境变量；Docker 时填根目录 `.env` | `AMAP_WEB_SERVICE_KEY` | Web 服务 Key，搜索附近店铺 |
| `frontend/.env.local` | `VITE_AMAP_JS_API_KEY` | Web 端（JS API）Key，渲染交互地图及前端搜索降级 |
| `frontend/.env.local` | `VITE_AMAP_SECURITY_JS_CODE` | 与 JS API Key 对应的安全密钥（如该 Key 要求） |

在项目根目录创建前端本地配置，已有文件则保留：

```powershell
if (-not (Test-Path frontend\.env.local)) { Copy-Item frontend\.env.example frontend\.env.local }
```

编辑 `frontend/.env.local`，将示例值替换为自己的配置：

```dotenv
VITE_AMAP_JS_API_KEY=your-amap-js-api-key
VITE_AMAP_SECURITY_JS_CODE=your-amap-security-js-code
```

本地后端需要在执行启动命令前，在同一窗口设置：

```powershell
$env:AMAP_WEB_SERVICE_KEY = 'your-amap-web-service-key'
```

前端 `VITE_*` 变量在构建时写入页面，根目录 `.env` 中的后端 Key 不会自动传给前端。修改 `frontend/.env.local` 后，本地开发需要重启 `npm run dev`，Docker 模式需要重新执行 `docker compose up -d --build`。

浏览器提示定位权限时选择允许，并在高德平台正确配置对应的访问域名。没有 JS API Key 时，交互地图无法加载。

### AI 问答

Docker 模式编辑根目录 `.env`：

```dotenv
AI_API_KEY=your-api-key
AI_BASE_URL=https://dashscope.aliyuncs.com/compatible-mode/v1
AI_MODEL=qwen-plus
```

保存后，在项目根目录执行 `docker compose up -d`，使容器应用新配置。

本地模式则在启动后端前，在同一个 PowerShell 窗口设置：

```powershell
$env:AI_API_KEY = 'your-api-key'
$env:AI_BASE_URL = 'https://dashscope.aliyuncs.com/compatible-mode/v1'
$env:AI_MODEL = 'qwen-plus'
```

后端也支持在 `AI_API_KEY` 未定义时读取 `DASHSCOPE_API_KEY`。为避免空值覆盖，以上启动流程统一使用 `AI_API_KEY`。AI 功能需要先登录；未配置 Key 时，应用仍可启动，但无法生成 AI 回答。AI 附近店铺推荐还需要后端高德 Web 服务 Key。

接口为 `POST /api/ai/query`，需要请求头 `Authorization: Bearer <登录得到的 token>`，请求体示例：

```json
{
  "message": "附近有什么适合安静聊天的咖啡店？"
}
```

## 常见启动问题

| 现象 | 处理方法 |
| --- | --- |
| Docker 无法连接服务 | 先启动 Docker Desktop，等待引擎就绪，并确认使用 Linux 容器 |
| Docker 提示 `3306` 被占用 | 在根目录 `.env` 将 `MYSQL_PORT` 改为 `3307` 后重新启动；容器间连接仍使用 `db:3306` |
| Docker 提示 `8080` 被占用 | 将根目录 `.env` 的 `APP_PORT` 改为 `8081`，重新启动后访问 `http://localhost:8081` |
| 本地后端提示数据库拒绝连接 / `Access denied` | 确认 MySQL 已启动，数据库存在，且当前窗口的 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD` 正确；根目录 `.env` 不会被自动读取 |
| 已有 Docker 数据库，修改 `.env` 密码后连接失败 | MySQL 初始化密码只在空数据卷首次创建时生效；让配置与已有数据库密码一致，或通过 MySQL 修改账号密码 |
| 本地后端提示端口已占用 | 停止占用 8080 的服务；如果用 `SERVER_PORT` 修改后端端口，需同步修改 `frontend/vite.config.js` 中的代理目标 |
| Node 版本不满足要求 / Vite 启动报错 | 使用 Node.js 22.12+，重新打开终端，执行 `npm ci` 后再次启动 |
| PowerShell 不允许执行 `npm.ps1` | 使用 `npm.cmd ci` 和 `npm.cmd run dev` 代替对应 npm 命令 |
| 前端能打开但接口报错 | 检查后端是否已启动，调用公开检查接口，并查看后端日志；检查 `frontend/.env.local` 中是否有指向旧地址的 `VITE_API_BASE_URL` |
| 地图或 AI 不可用 | 检查对应 Key、网络和登录状态；按上文区分后端环境变量与前端构建变量 |
| Flyway 迁移失败 | 查看后端日志中的具体 SQL 错误，确认使用 MySQL 8、目标库结构匹配；已有数据时不要通过删库或删除数据卷解决 |

## 项目目录

```text
BSCM/
├─ backend/                     Spring Boot 后端与 Maven Wrapper
│  └─ src/main/resources/
│     ├─ application.yaml        后端配置及环境变量默认值
│     └─ db/migration/           Flyway 建表、初始数据和后续迁移
├─ frontend/                    Vue 前端
│  ├─ .env.example              前端地图配置示例
│  └─ vite.config.js            本地开发的 API 代理配置
├─ .env.example                 Docker 环境配置示例
├─ docker-compose.yml           应用与数据库编排
└─ Dockerfile                   前端、后端多阶段构建
```
