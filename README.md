# 图书管理系统

这是一个数据库课程大作业项目框架，面向“图书管理系统”选题。项目采用 Spring Boot 3 + MySQL 8 + Vue 3 + Electron，支持后续打包为本地 Windows 桌面 exe。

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

## Windows exe 打包

在 Windows PowerShell 中执行：

```powershell
.\scripts\build-win-exe.ps1
```

脚本会构建后端 jar、构建桌面端并调用 electron-builder 生成 Windows 安装包。MySQL 仍由 Docker Compose 提供；启动 exe 前请先执行：

```powershell
docker compose up -d mysql
```

## 项目验证

```bash
node scripts/verify-project.mjs
docker compose config --quiet
```

## 课程文档

`docs/` 中提供与课程截图要求匹配的文档初稿：

- `01-需求分析.md`
- `02-系统设计.md`
- `03-数据库设计.md`
- `04-系统实现.md`
- `05-测试和评价.md`
- `06-实验总结.md`
- `presentation-outline.md`

