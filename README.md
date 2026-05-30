# 图书管理系统

这是一个数据库课程大作业项目框架，面向“图书管理系统”选题。项目采用 Spring Boot 3 + MySQL 8 + Vue 3 + Electron，支持读者自助注册、账号登录、图书查询、借阅记录查询和馆员借还书业务，并可打包为本地 Windows 桌面 exe。Windows 安装包可以内置 Java runtime、后端 jar、初始化 SQL 和便携版 MySQL，运行端无需 Docker Desktop。

## 项目结构

```text
sql_2/
├── library-backend/      # Spring Boot 3 后端 API
├── library-desktop/      # Electron + Vue 3 桌面端
├── library-mysql/        # MySQL 初始化镜像
├── docs/                 # 课程报告材料
├── scripts/              # 验证和 Windows 打包脚本
├── docker-compose.yml
└── README.md
```

## 技术栈

- 后端：Java 17、Spring Boot 3、Spring Web、Validation、MyBatis-Plus、JWT、BCrypt、MySQL 8
- 桌面端：Electron、Vue 3、Vite、Vue Router、Pinia、Axios、Element Plus
- 数据库：MySQL 8，使用主键、外键、唯一约束、检查约束、索引和审计日志

## 本地开发运行

启动 MySQL：

```bash
docker compose up -d mysql
```

启动后端：

```bash
cd library-backend
mvn spring-boot:run
```

启动桌面端开发模式：

```bash
cd library-desktop
npm install
npm run dev
```

默认访问：

```text
后端健康检查：http://127.0.0.1:18080/api/health
后端就绪检查：http://127.0.0.1:18080/api/ready
MySQL：127.0.0.1:3308
```

## 演示账号

| 角色 | 用户名 | 密码 |
|---|---|---|
| 管理员 | admin | admin123456 |
| 馆员 | librarian | user123456 |

读者账号可在登录页点击“读者自助注册”创建。注册成功后系统会自动生成 `reader` 读者档案、`user_account` 登录账号，并通过 `user_account.reader_id` 绑定两者。

## Windows exe 打包

在 Windows PowerShell 中执行：

```powershell
.\scripts\build-win-exe.ps1
```

脚本会完成以下工作：

- 构建 Spring Boot 后端 jar，并复制到 `library-desktop/resources/backend/`
- 使用 `jlink` 从本机 JDK 17 生成内置 Java runtime，并复制到 `library-desktop/resources/runtime/`
- 下载或读取 MySQL 8 Windows ZIP 版，复制为 `library-desktop/resources/mysql/`
- 复制 `schema.sql` 和 `data.sql` 到 `library-desktop/resources/sql/`
- 构建 Vue 前端并调用 electron-builder 生成 Windows 安装包

默认 MySQL ZIP 下载地址为 MySQL 官方下载地址。若演示环境无法联网，可先手动下载 ZIP，然后执行：

```powershell
.\scripts\build-win-exe.ps1 -MysqlZipPath "D:\downloads\mysql-8.0.46-winx64.zip"
```

如果暂时只想测试打包流程，也可以跳过内置依赖，但生成的 exe 会回退到系统环境：

```powershell
.\scripts\build-win-exe.ps1 -SkipRuntimeBundle -SkipMysqlBundle
```

打包后的 exe 启动时会优先使用内置 Java runtime 和便携版 MySQL。首次启动会在用户数据目录中初始化 MySQL 数据目录、执行建表和种子数据脚本，然后启动后端服务。默认内置 MySQL 端口为 `33306`，可通过环境变量 `EMBEDDED_MYSQL_PORT` 调整。

如果启动时提示“后端未就绪”或“内置 MySQL 启动失败”，优先查看诊断日志：

```text
%APPDATA%\library-desktop\logs\backend.log
%APPDATA%\library-desktop\logs\mysql.log
```

## 运行端依赖

正常执行完整打包脚本后，运行端无需 Docker Desktop，也不需要用户手动安装 Java 或 MySQL。仍需注意：

- 安装目录和用户数据目录需要有写入权限
- `18080` 和 `33306` 端口不能被其他程序占用
- 极少数干净 Windows 环境可能缺少 MySQL 所需的 Microsoft Visual C++ Runtime，需要安装对应运行库

Docker Compose 仍保留为开发模式的数据库启动方式：

```powershell
docker compose up -d mysql
```

## 项目验证

```bash
node scripts/verify-project.mjs
node scripts/verify-embedded-runtime.mjs
docker compose config --quiet
```

## 课程文档

`docs/` 中提供与课程截图要求匹配的课程文档：

- `01-需求分析.md`
- `02-系统设计.md`
- `03-数据库设计.md`
- `04-系统实现.md`
- `05-测试和评价.md`
- `06-实验总结.md`
- `07-问题记录.md`
- `presentation-outline.md`
