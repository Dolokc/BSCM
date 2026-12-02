# 拾光美食前端

## 本地启动

推荐从项目根目录使用 Docker 启动完整应用：

```powershell
docker compose up -d --build
```

浏览器打开 `http://localhost:8080`。

仅开发前端时，先启动后端：

```powershell
cd ..\backend
mvn spring-boot:run
```

再启动前端：

```powershell
cd ..\frontend
npm install
npm run dev
```

浏览器打开 `http://localhost:5173/`。

开发服务器会把 `/api` 请求代理到 `http://localhost:8080`。如果前后端部署在不同域名，可以创建 `.env.local`：

```env
VITE_API_BASE_URL=http://localhost:8080
```

## 已接入功能

- 附近食品店与饮品店推荐
- 后端数据库店铺降级展示
- 登录、注册、JWT 自动鉴权
- 店铺详情、菜单查询和菜单补充
- 店铺收藏
- 社区笔记发布、删除
- 笔记评论、评论删除
