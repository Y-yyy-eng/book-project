# 用 Docker 打包与分享 Booksea 前端

这个方案把 **Vue 前端构建 + Nginx 运行环境** 一起装进镜像。对方不需要安装 Node.js，只要有 Docker 就能运行。

> 说明：当前镜像只包含前端。首页、书库等静态内容可直接看；登录、购物车、订单、后台等依赖 `/api` 的功能，需要后端（MySQL + Redis + Nacos + Auth/book/gateway）一起部署，见文末。

---

## 对方没有安装 Docker 怎么办？

**Windows 电脑可以完全不装 Docker**，用免安装便携包即可：

```powershell
cd D:\project\demo\deploy
.\build-portable.ps1
```

产物：`deploy\dist\booksea-portable-windows.zip`（约 15.7 MB）。

对方拿到后：

1. 解压到任意文件夹；
2. 双击 `Start-Booksea.cmd`；
3. 浏览器自动打开 `http://127.0.0.1:8080`（端口被占用会自动往后换，窗口里会显示实际地址）；
4. 关闭黑色窗口即停止服务。

包里包含：

| 文件 | 作用 |
| --- | --- |
| `Start-Booksea.cmd` | 双击入口 |
| `server.ps1` | 用 Windows 自带 PowerShell 写的迷你静态服务器：SPA 路由回退、缓存头、`/api` 转发到 `127.0.0.1:8081` |
| `web\` | 打包好的页面、样式、图片 |
| `README.txt` | 给使用者的说明 |

对方**不需要**安装 Docker、Node.js、Java、IIS 或任何运行时，Windows 10/11 自带的 PowerShell 5.1 就够用。服务只监听 `127.0.0.1`，不会对外开放。

> 为什么不直接发 `.exe`：Windows 11 的 Smart App Control 和不少公司的 Device Guard 策略会拦截未签名的自编译 exe。用系统自带的 `powershell.exe` 跑脚本，兼容性更好。

限制：

- 这是**纯前端**包：首页、书库、图书详情、关于等页面可直接浏览；登录、购物车、订单、后台需要后端接口，后端没启动时这些操作会失败，但浏览不受影响。
- 只能在 **Windows** 上这样跑；macOS / Linux 需要下面的 Docker 方案。
- 如果对方公司策略彻底禁止运行 PowerShell 脚本（ExecutionPolicy 被组策略锁成 AllSigned），便携包会启动失败，这种情况只能改用 Docker。

---

## Docker 方案（跨平台）

## 方式一：把源码包发给对方（对方有 Docker）

生成压缩包：

```powershell
cd D:\project\demo\deploy
.\package-source.ps1
```

得到 `deploy\dist\booksea-docker-source.zip`，发给对方。对方解压后，在项目根目录执行：

```bash
docker compose up -d --build
```

浏览器打开 <http://localhost:8080>。首次构建需要拉取 Node 和 Nginx 镜像，并安装 npm 依赖。

常用命令：

```bash
docker compose logs -f web     # 看日志
docker compose down            # 停止并删除容器
docker compose up -d --build   # 改代码后重新构建
```

---

## 方式二：只发镜像（推荐给不想装 Node、不想构建的人）

### 1. 你这边构建并导出

先安装并启动 Docker Desktop，然后执行：

```powershell
cd D:\project\demo\deploy
.\build-image.ps1
```

会生成 `deploy\dist\booksea-web-1.0.tar`。

如果 npm 下载慢，可以使用国内镜像：

```powershell
.\build-image.ps1 -NpmRegistry https://registry.npmmirror.com
```

### 2. 对方导入并运行

把 `.tar` 文件发给对方，对方执行：

```bash
docker load -i booksea-web-1.0.tar
docker run -d --name booksea-web -p 8080:80 --add-host=host.docker.internal:host-gateway --restart unless-stopped booksea-web:1.0
```

打开 <http://localhost:8080>。停止/删除：

```bash
docker stop booksea-web
docker rm booksea-web
```

---

## 修改端口

默认宿主机端口是 `8080`（容器内始终是 80）。改成 9090：

PowerShell：

```powershell
$env:WEB_PORT=9090
docker compose up -d --build
```

macOS / Linux：

```bash
WEB_PORT=9090 docker compose up -d --build
```

---

## 为什么需要这些文件

| 文件 | 作用 |
| --- | --- |
| `Vue/Dockerfile` | 两阶段构建：Node 编译，Nginx 运行 |
| `Vue/.dockerignore` | 排除 `node_modules`、`dist` 等，避免构建上下文过大 |
| `Vue/nginx/default.conf.template` | SPA 路由回退、静态缓存、`/api` 反向代理 |
| `docker-compose.yml` | 一条命令构建并启动前端容器 |
| `deploy/build-image.ps1` | 构建镜像并 `docker save` 成可发送的 tar |
| `deploy/package-source.ps1` | 生成不含 `node_modules` 的源码压缩包 |

Nginx 已经处理 Vue Router 的 history 模式：直接访问 `/books` 这类地址不会 404。

---

## 连接后端

容器里的 `localhost` 指容器自己，不是你的电脑。因此：

- 后端跑在**宿主机**：默认 `API_UPSTREAM=host.docker.internal`，容器通过它访问宿主机的 `8081` 网关。Linux 需要 compose 里的 `extra_hosts`，已经配好。
- 后端跑在**同一个 compose 网络**：把 `API_UPSTREAM` 改成网关的服务名，例如：

```yaml
environment:
  API_UPSTREAM: gateway
```

前端请求 `/api/...` 会被 Nginx 转发到 `http://<API_UPSTREAM>:8081`，浏览器端不产生跨域。

---

## 想打包完整全栈项目

当前 `deploy/docker-compose.yml` 是**开发环境**：MySQL 用宿主机的，网关也在 IDEA 里启动，不适合直接发给别人。要变成别人电脑上一键运行的全栈包，还需要补三样东西：

1. **数据库初始化 SQL**：导出你本机 MySQL 的库（当前 `sql` 目录没有完整 dump）。
2. **Nacos 配置**：`auth.properties`、`book.properties`、`gateway.properties`，或改成 Spring 环境变量注入。
3. **三个后端镜像**：`Auth`、`book`、`gateway` 的 Dockerfile（Java 21 + Maven 构建），再和 MySQL、Redis、Nacos 放进同一个 compose。

准备好数据库 dump 后，可以把 `Auth`、`book`、`gateway`、MySQL、Redis、Nacos、web 做成一个 `docker compose up -d` 启动的完整包；数据量大时镜像也会更大，通常通过 `docker save` 发 tar，或推到镜像仓库让对方 `docker pull`。

---

## 常见问题

**对方没有 Docker**：Windows 用户直接用上面「对方没有安装 Docker 怎么办？」里的免安装便携包；macOS / Linux 用户再安装 Docker Desktop 或 Docker Engine。

**8080 端口被占用**：用上面的 `WEB_PORT` 改成其他端口。

**苹果 M 系列芯片**：在 Apple Silicon 上构建的镜像默认是 `linux/arm64`；如果对方是 Intel/AMD 电脑，构建时加：

```bash
docker build --platform linux/amd64 -t booksea-web:1.0 ./Vue
```

**构建很慢**：第一次要下载 Node/Nginx 基础镜像和 npm 依赖，之后有缓存会快很多。国内网络建议加 `-NpmRegistry https://registry.npmmirror.com`。

**改了前端代码没变化**：重新执行 `docker compose up -d --build`，不要只 `restart`。