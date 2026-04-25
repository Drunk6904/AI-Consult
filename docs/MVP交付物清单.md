# AI智能客服系统 MVP 交付物清单

> **文档版本**: v1.0  
> **创建日期**: 2026-04-25  
> **项目名称**: AI智能客服系统  
> **交付阶段**: MVP（最小可行产品）

---

## 一、交付物列表

### 1.1 源代码

#### 1.1.1 后端源码

| 目录/文件 | 说明 | 备注 |
|----------|------|------|
| `ai_consult_backend/src/main/java/` | 后端Java源代码 | Spring Boot 3.2.x |
| `ai_consult_backend/pom.xml` | Maven项目配置文件 | 包含所有依赖声明 |
| `ai_consult_backend/mvnw` | Maven Wrapper脚本 | 无需预装Maven |
| `ai_consult_backend/mvnw.cmd` | Maven Wrapper脚本 | 无需预装Maven |

**核心模块说明**：
- `config/` - 配置类（安全、WebSocket、CORS等）
- `controller/` - REST API控制器（20+个接口）
- `service/` - 业务逻辑层
- `model/` - 数据模型实体类
- `repository/` - 数据访问层
- `dto/` - 数据传输对象
- `vo/` - 视图对象
- `exception/` - 异常处理

#### 1.1.2 前端源码

| 目录/文件 | 说明 | 备注 |
|----------|------|------|
| `ai_consult_frontend/apps/admin/` | 管理端应用源码 | Vue 3 + Vite |
| `ai_consult_frontend/apps/client/` | 客户端应用源码 | Vue 3 + Vite |
| `ai_consult_frontend/packages/chat-sdk/` | 聊天SDK共享包 | 可独立使用 |
| `ai_consult_frontend/package.json` | Monorepo根配置 | pnpm workspace |
| `ai_consult_frontend/pnpm-workspace.yaml` | pnpm工作区配置 | Monorepo架构 |

**前端应用说明**：
- **管理端**：知识库管理、用户管理、数据分析、客服工作台等
- **客户端**：智能客服对话、历史记录、订单管理、个人中心等

#### 1.1.3 测试代码

| 目录 | 说明 | 覆盖范围 |
|------|------|---------|
| `ai_consult_backend/src/test/java/` | 后端单元测试和集成测试 | 核心业务逻辑 |
| `ai_consult_frontend/apps/*/tests/` | 前端测试代码（如有） | 组件和页面测试 |

**测试覆盖模块**：
- 认证授权模块
- 聊天模块
- 知识库管理模块
- 人工客服模块
- WebSocket通信模块
- 健康检查模块

---

### 1.2 构建产物

#### 1.2.1 后端构建产物

| 文件 | 生成命令 | 说明 |
|------|---------|------|
| `ai_consult_backend/target/ai_consult_backend-0.0.1-SNAPSHOT.jar` | `mvn clean package` | 可执行JAR包 |
| `ai_consult_backend/target/classes/` | `mvn compile` | 编译后的类文件 |

**构建要求**：
- Java 21+
- Maven 3.8+（或使用Maven Wrapper）

#### 1.2.2 前端构建产物

| 目录 | 生成命令 | 说明 |
|------|---------|------|
| `ai_consult_frontend/apps/admin/dist/` | `pnpm build:admin` | 管理端静态文件 |
| `ai_consult_frontend/apps/client/dist/` | `pnpm build:client` | 客户端静态文件 |
| `ai_consult_frontend/packages/chat-sdk/dist/` | `pnpm --filter chat-sdk build` | 聊天SDK构建产物 |

**构建要求**：
- Node.js 18+
- pnpm 8+

---

### 1.3 环境变量模板

| 文件 | 说明 |
|------|------|
| `ai_consult_backend/.env.example` | 后端环境变量模板 |

**必需配置项**：
- `DIFY_API_URL` - Dify API基础URL
- `DIFY_WORKFLOW_API_KEY` - Workflow API密钥
- `DIFY_CHATFLOW_API_KEY` - Chatflow API密钥
- `DIFY_DATASET_API_KEY` - Dataset API密钥
- `DIFY_KNOWLEDGE_BASE_ID` - 公开知识库ID
- `DIFY_KNOWLEDGE_PRIVATE_BASE_ID` - 私有知识库ID
- `JWT_SECRET_KEY` - JWT签名密钥（≥32字符）
- `DB_URL` - 数据库连接URL
- `DB_USERNAME` - 数据库用户名
- `DB_PASSWORD` - 数据库密码

**可选配置项**：
- `JWT_EXPIRATION_TIME` - Token过期时间
- `FEATURE_FLAG_WORKFLOW_TYPE` - 功能切换标志
- `DIFY_STREAMING_ENABLED` - 流式输出开关
- `MAX_FILE_SIZE` - 最大上传文件大小

---

### 1.4 部署步骤文档

| 文档 | 路径 | 说明 |
|------|------|------|
| 系统文档 | `docs/系统文档.md` | 完整技术文档，包含部署章节 |
| API文档 | `docs/API文档.md` | API接口文档 |
| TODO文档 | `docs/TODO.md` | 项目开发计划和进度 |
| AI工作记录 | `docs/AI工作记录.md` | 开发过程记录 |

**部署步骤概要**：

#### 步骤1：环境准备
```bash
# 安装Java 21
# 安装Node.js 18+
# 安装pnpm
npm install -g pnpm

# 安装PostgreSQL 16+
# 安装pgvector扩展
```

#### 步骤2：数据库初始化
```bash
# 创建数据库
CREATE DATABASE ai_consult;

# 启用pgvector扩展
CREATE EXTENSION IF NOT EXISTS vector;

# 执行初始化脚本
psql -d ai_consult -f ai_consult_backend/init_mysql.sql
```

#### 步骤3：后端部署
```bash
cd ai_consult_backend

# 配置环境变量
cp .env.example .env
# 编辑.env文件，填写真实配置

# 构建项目
./mvnw clean package -DskipTests

# 运行应用
java -jar target/ai_consult_backend-0.0.1-SNAPSHOT.jar
```

#### 步骤4：前端部署
```bash
cd ai_consult_frontend

# 安装依赖
pnpm install

# 构建管理端
pnpm build:admin

# 构建客户端
pnpm build:client

# 部署到Web服务器（如Nginx）
# 将dist目录内容复制到Web服务器根目录
```

#### 步骤5：Dify平台配置
```bash
# 确保Dify平台正常运行
# 创建Workflow和Chatflow应用
# 获取API密钥并配置到.env文件
```

---

### 1.5 验收用例

#### 1.5.1 功能验收清单

| 功能模块 | 验收项 | 验收标准 | 状态 |
|---------|--------|---------|------|
| **认证授权** | 用户注册 | 可正常注册新用户 | ✅ |
| | 用户登录 | 登录成功返回JWT Token | ✅ |
| | 权限验证 | 不同角色访问对应权限资源 | ✅ |
| **AI智能问答** | 知识库检索 | 根据问题检索相关知识 | ✅ |
| | AI回答生成 | 基于RAG生成准确回答 | ✅ |
| | 流式输出 | 支持SSE流式返回 | ✅ |
| **知识库管理** | 文档上传 | 支持PDF/Word/Excel/TXT | ✅ |
| | 文档解析 | 正确解析文档内容 | ✅ |
| | 向量化存储 | 文档向量化并存储 | ✅ |
| **人工客服** | 客服上线 | 客服可切换在线状态 | ✅ |
| | 会话转接 | 支持客服间转接会话 | ✅ |
| | 实时消息 | WebSocket实时通信 | ✅ |
| **用户管理** | 用户CRUD | 增删改查功能正常 | ✅ |
| | 角色管理 | 角色权限配置正常 | ✅ |
| **订单管理** | 订单CRUD | 订单管理功能正常 | ✅ |
| | 服务记录 | 服务记录管理正常 | ✅ |
| **数据分析** | 统计看板 | 数据统计展示正常 | ✅ |
| | 日志记录 | 全量记录咨询日志 | ✅ |

#### 1.5.2 性能验收标准

| 指标 | 标准 | 测试方法 |
|------|------|---------|
| API响应时间 | < 500ms（非AI接口） | 压力测试 |
| AI问答响应 | < 3s（首字节） | 实际测试 |
| 并发用户数 | ≥ 100 | 压力测试 |
| 数据库查询 | < 100ms | 慢查询日志 |

#### 1.5.3 安全验收清单

| 安全项 | 验收标准 | 状态 |
|--------|---------|------|
| JWT认证 | Token有效且可验证 | ✅ |
| 密码加密 | BCrypt加密存储 | ✅ |
| SQL注入防护 | 使用JPA参数化查询 | ✅ |
| XSS防护 | 前端输入过滤 | ✅ |
| CORS配置 | 正确配置跨域策略 | ✅ |
| 敏感信息保护 | .env文件不提交 | ✅ |

---

### 1.6 演示脚本

#### 1.6.1 演示环境准备

**环境清单**：
- 后端服务：`http://localhost:8080`
- 管理端：`http://localhost:3001`
- 客户端：`http://localhost:3002`
- Dify平台：`http://localhost`（或云端地址）

**演示账号**：
- 管理员：`admin` / `admin123`
- 客服：`agent` / `agent123`
- 用户：`user` / `user123`

#### 1.6.2 演示场景脚本

**场景一：用户智能问答（5分钟）**

```
1. 打开客户端首页
2. 点击"开始咨询"按钮
3. 输入问题："如何办理退货？"
4. 观察AI实时回答（流式输出）
5. 继续追问："退货需要多长时间？"
6. 观察上下文理解能力
7. 查看历史记录列表
```

**场景二：知识库管理（5分钟）**

```
1. 登录管理端（admin账号）
2. 进入"知识库管理"页面
3. 上传PDF文档（演示文档）
4. 查看文档解析进度
5. 文档解析完成后，在客户端测试问答
6. 验证新知识是否生效
```

**场景三：人工客服转接（5分钟）**

```
1. 用户端点击"转人工客服"
2. 客服端（agent账号）收到新会话通知
3. 客服接受会话，开始实时对话
4. 演示客服状态切换（在线/忙碌/离线）
5. 演示会话转接功能
6. 客服结束会话
```

**场景四：数据分析看板（3分钟）**

```
1. 登录管理端
2. 进入"数据分析"页面
3. 查看用户数量、API调用次数等统计
4. 查看热门问题排行
5. 查看低置信度问题列表
6. 演示时间范围筛选
```

**场景五：用户和权限管理（3分钟）**

```
1. 进入"用户管理"页面
2. 创建新用户并分配角色
3. 使用新用户登录验证权限
4. 进入"角色管理"页面
5. 修改角色权限
6. 验证权限变更生效
```

---

## 二、交付目录建议

### 2.1 推荐目录结构

```
Ai-Consult-Delivery/
│
├── 01-源代码/
│   ├── backend/                          # 后端源码
│   │   ├── src/
│   │   ├── pom.xml
│   │   ├── mvnw
│   │   └── mvnw.cmd
│   │
│   ├── frontend/                         # 前端源码
│   │   ├── apps/
│   │   │   ├── admin/                    # 管理端
│   │   │   └── client/                   # 客户端
│   │   ├── packages/
│   │   │   └── chat-sdk/                 # 聊天SDK
│   │   ├── package.json
│   │   └── pnpm-workspace.yaml
│   │
│   └── tests/                            # 测试代码
│       ├── backend/
│       └── frontend/
│
├── 02-构建产物/
│   ├── backend/
│   │   └── ai_consult_backend-0.0.1-SNAPSHOT.jar
│   │
│   └── frontend/
│       ├── admin-dist/                   # 管理端构建产物
│       └── client-dist/                  # 客户端构建产物
│
├── 03-配置文件/
│   ├── .env.example                      # 环境变量模板
│   ├── application.properties.example    # Spring配置模板
│   └── nginx.conf.example                # Nginx配置示例
│
├── 04-数据库/
│   ├── init_mysql.sql                    # 数据库初始化脚本
│   ├── schema.sql                        # 表结构定义
│   └── sample-data.sql                   # 示例数据（可选）
│
├── 05-部署文档/
│   ├── 部署指南.md                       # 详细部署步骤
│   ├── 环境要求.md                       # 硬件软件要求
│   ├── Docker部署指南.md                 # Docker部署方式
│   └── 常见问题.md                       # 部署常见问题
│
├── 06-验收文档/
│   ├── 验收清单.xlsx                     # 功能验收表格
│   ├── 测试报告.pdf                      # 测试结果报告
│   └── 性能测试报告.pdf                  # 性能测试结果
│
├── 07-演示材料/
│   ├── 演示脚本.md                       # 演示流程脚本
│   ├── 演示视频/                         # 演示视频文件
│   ├── 演示PPT/                          # 演示PPT文件
│   └── 演示数据/                         # 演示用示例数据
│
├── 08-技术文档/
│   ├── 系统文档.md                       # 完整技术文档
│   ├── API文档.md                        # API接口文档
│   ├── 架构设计.md                       # 系统架构设计
│   └── 数据库设计.md                     # 数据库设计文档
│
├── 09-用户手册/
│   ├── 管理员手册.pdf                    # 管理员操作手册
│   ├── 客服手册.pdf                      # 客服操作手册
│   └── 用户手册.pdf                      # 终端用户手册
│
├── 10-第三方依赖/
│   ├── Dify部署指南.md                   # Dify平台部署
│   ├── PostgreSQL安装指南.md             # PostgreSQL安装
│   └── Ollama部署指南.md                 # Ollama部署（可选）
│
└── README.md                             # 交付物总览说明
```

### 2.2 README.md 内容模板

```markdown
# AI智能客服系统 MVP 交付物

## 项目概述
- 项目名称：AI智能客服系统
- 版本：MVP v1.0
- 交付日期：2026-04-25

## 快速开始
1. 查看 `05-部署文档/部署指南.md`
2. 配置 `03-配置文件/.env.example`
3. 部署后端和前端服务
4. 按照 `07-演示材料/演示脚本.md` 进行验收

## 目录说明
- `01-源代码/` - 完整源代码
- `02-构建产物/` - 可直接部署的构建产物
- `03-配置文件/` - 配置文件模板
- `04-数据库/` - 数据库初始化脚本
- `05-部署文档/` - 部署相关文档
- `06-验收文档/` - 验收清单和测试报告
- `07-演示材料/` - 演示脚本和视频
- `08-技术文档/` - 技术文档
- `09-用户手册/` - 用户操作手册
- `10-第三方依赖/` - 第三方系统部署指南

## 联系方式
- 技术支持：[联系方式]
- 项目经理：[联系方式]
```

---

## 三、交付注意事项

### 3.1 敏感信息处理

#### 3.1.1 必须移除的敏感信息

| 类型 | 位置 | 处理方式 |
|------|------|---------|
| `.env`文件 | `ai_consult_backend/.env` | **删除**，仅保留`.env.example` |
| API密钥 | 源码中的硬编码密钥 | **移除**，改为环境变量 |
| 数据库密码 | 配置文件中的明文密码 | **移除**，使用占位符 |
| JWT密钥 | 源码中的硬编码密钥 | **移除**，改为环境变量 |
| 测试数据 | 包含真实用户信息的测试数据 | **脱敏**或删除 |

#### 3.1.2 配置文件检查清单

```bash
# 检查.env文件
find . -name ".env" -type f

# 检查硬编码密钥
grep -r "sk-" . --include="*.java" --include="*.js" --include="*.vue"
grep -r "password" . --include="*.properties" --include="*.yml"

# 检查日志文件
find . -name "*.log" -type f
```

#### 3.1.3 敏感信息替换示例

**错误示例**：
```properties
# application.properties
spring.datasource.password=MySecretPassword123
jwt.secret=hardcoded-secret-key
```

**正确示例**：
```properties
# application.properties
spring.datasource.password=${DB_PASSWORD}
jwt.secret=${JWT_SECRET_KEY}
```

---

### 3.2 账号权限管理

#### 3.2.1 默认账号处理

| 账号类型 | 默认账号 | 处理方式 |
|---------|---------|---------|
| 管理员 | admin/admin123 | **强制修改密码** |
| 客服 | agent/agent123 | **强制修改密码** |
| 测试用户 | test/test123 | **删除**或禁用 |
| 数据库 | root/123456 | **修改密码** |

#### 3.2.2 权限配置建议

```sql
-- 创建交付专用管理员账号
INSERT INTO users (username, password, email, enabled)
VALUES ('delivery_admin', '$2a$10$...', 'admin@company.com', true);

-- 分配管理员角色
INSERT INTO user_roles (user_id, role_id)
VALUES (LAST_INSERT_ID(), 1);

-- 禁用测试账号
UPDATE users SET enabled = false WHERE username LIKE 'test%';
```

#### 3.2.3 权限清单

| 角色 | 权限范围 | 说明 |
|------|---------|------|
| ADMIN | 所有功能 | 系统管理员 |
| AGENT | 客服工作台、知识库查看 | 客服人员 |
| USER | 客户端功能 | 普通用户 |

---

### 3.3 数据清理

#### 3.3.1 必须清理的数据

| 数据类型 | 清理方式 | SQL示例 |
|---------|---------|---------|
| 测试用户 | 删除 | `DELETE FROM users WHERE username LIKE 'test%';` |
| 测试会话 | 删除 | `DELETE FROM chat_sessions WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'test%');` |
| 测试消息 | 删除 | `DELETE FROM chat_messages WHERE session_id IN (SELECT id FROM chat_sessions WHERE ...);` |
| 测试订单 | 删除 | `DELETE FROM orders WHERE user_id IN (SELECT id FROM users WHERE username LIKE 'test%');` |
| 日志文件 | 清空 | `TRUNCATE TABLE system_logs;` |

#### 3.3.2 数据清理脚本

```sql
-- 数据清理脚本（clean_test_data.sql）

-- 1. 备份重要数据（可选）
CREATE TABLE users_backup AS SELECT * FROM users WHERE username NOT LIKE 'test%';

-- 2. 删除测试数据
DELETE FROM chat_messages WHERE session_id IN (
    SELECT id FROM chat_sessions WHERE user_id IN (
        SELECT id FROM users WHERE username LIKE 'test%'
    )
);

DELETE FROM chat_sessions WHERE user_id IN (
    SELECT id FROM users WHERE username LIKE 'test%'
);

DELETE FROM orders WHERE user_id IN (
    SELECT id FROM users WHERE username LIKE 'test%'
);

DELETE FROM users WHERE username LIKE 'test%';

-- 3. 重置自增ID（可选）
ALTER SEQUENCE users_id_seq RESTART WITH 1;

-- 4. 清理日志
TRUNCATE TABLE system_logs;

-- 5. 验证清理结果
SELECT COUNT(*) AS remaining_test_users FROM users WHERE username LIKE 'test%';
```

#### 3.3.3 数据保留建议

| 数据类型 | 是否保留 | 说明 |
|---------|---------|------|
| 系统配置 | ✅ 保留 | 知识库配置、系统参数 |
| 角色权限 | ✅ 保留 | 角色和权限定义 |
| 示例知识库 | ✅ 保留 | 用于演示的知识库数据 |
| 用户数据 | ❌ 清理 | 所有测试用户数据 |
| 会话数据 | ❌ 清理 | 所有测试会话和消息 |
| 日志数据 | ❌ 清理 | 系统运行日志 |

---

### 3.4 回滚方案

#### 3.4.1 数据库回滚

**方案一：数据库备份恢复**

```bash
# 交付前备份
pg_dump -U ai_consult -d ai_consult > backup_before_delivery_$(date +%Y%m%d).sql

# 回滚操作
psql -U ai_consult -d ai_consult < backup_before_delivery_YYYYMMDD.sql
```

**方案二：版本化数据库迁移**

```sql
-- 创建回滚脚本（rollback_to_v1.0.sql）
-- 记录每个版本的数据库变更，支持回滚到任意版本
```

#### 3.4.2 应用回滚

**后端回滚**：
```bash
# 保留旧版本JAR包
cp ai_consult_backend-0.0.1-SNAPSHOT.jar ai_consult_backend-0.0.1-SNAPSHOT.jar.bak

# 回滚操作
systemctl stop ai-consult-backend
cp ai_consult_backend-0.0.1-SNAPSHOT.jar.bak ai_consult_backend-0.0.1-SNAPSHOT.jar
systemctl start ai-consult-backend
```

**前端回滚**：
```bash
# 保留旧版本构建产物
mv dist dist.backup.$(date +%Y%m%d)

# 回滚操作
mv dist.backup.YYYYMMDD dist
```

#### 3.4.3 配置回滚

```bash
# 备份配置文件
cp .env .env.backup.$(date +%Y%m%d)

# 回滚配置
cp .env.backup.YYYYMMDD .env
systemctl restart ai-consult-backend
```

#### 3.4.4 回滚检查清单

| 检查项 | 检查命令 | 预期结果 |
|--------|---------|---------|
| 数据库连接 | `psql -U ai_consult -d ai_consult -c "SELECT 1;"` | 连接成功 |
| 后端服务 | `curl http://localhost:8080/actuator/health` | 状态UP |
| 前端访问 | `curl http://localhost:3001` | 返回HTML |
| API功能 | `curl http://localhost:8080/api/v1/health` | 返回成功 |

---

## 四、交付后支持计划

### 4.1 问题响应机制

#### 4.1.1 问题分级

| 级别 | 定义 | 响应时间 | 解决时间 |
|------|------|---------|---------|
| P0 - 紧急 | 系统崩溃、数据丢失、安全漏洞 | 1小时 | 4小时 |
| P1 - 严重 | 核心功能不可用、性能严重下降 | 4小时 | 24小时 |
| P2 - 一般 | 非核心功能异常、UI显示问题 | 24小时 | 3个工作日 |
| P3 - 建议 | 优化建议、功能改进 | 3个工作日 | 下个版本 |

#### 4.1.2 问题响应流程

```
用户报告问题
    ↓
技术支持接收（15分钟内确认）
    ↓
问题分级（30分钟内完成）
    ↓
指派责任人（P0/P1立即指派）
    ↓
问题诊断（根据级别确定时间）
    ↓
制定解决方案
    ↓
实施修复
    ↓
测试验证
    ↓
用户确认
    ↓
问题关闭
```

#### 4.1.3 联系方式

| 角色 | 姓名 | 电话 | 邮箱 | 工作时间 |
|------|------|------|------|---------|
| 项目经理 | [姓名] | [电话] | [邮箱] | 9:00-18:00 |
| 技术负责人 | [姓名] | [电话] | [邮箱] | 9:00-18:00 |
| 后端开发 | [姓名] | [电话] | [邮箱] | 9:00-18:00 |
| 前端开发 | [姓名] | [电话] | [邮箱] | 9:00-18:00 |
| 值班支持 | [姓名] | [电话] | [邮箱] | 7x24小时 |

---

### 4.2 迭代节奏

#### 4.2.1 版本规划

| 版本 | 计划时间 | 主要内容 | 状态 |
|------|---------|---------|------|
| v1.0 MVP | 2026-04-25 | 核心功能交付 | ✅ 已完成 |
| v1.1 | 2026-05-15 | Bug修复、性能优化 | 计划中 |
| v1.2 | 2026-06-01 | 功能增强、用户体验优化 | 计划中 |
| v2.0 | 2026-07-01 | 新功能开发、架构升级 | 规划中 |

#### 4.2.2 迭代周期

- **小版本迭代**：每2周一次（v1.1, v1.2...）
  - Bug修复
  - 小功能优化
  - 性能调优
  
- **大版本迭代**：每1-2个月一次（v2.0, v3.0...）
  - 新功能开发
  - 架构升级
  - 重大改进

#### 4.2.3 发布流程

```
开发完成
    ↓
代码审查
    ↓
测试验证（单元测试、集成测试、UAT）
    ↓
预发布环境部署
    ↓
验收测试
    ↓
生产环境部署
    ↓
发布通知
    ↓
版本归档
```

---

### 4.3 需求变更管理

#### 4.3.1 变更申请流程

```
提交变更申请
    ↓
变更评估（技术可行性、工作量、影响范围）
    ↓
变更审批（项目经理、技术负责人）
    ↓
变更计划（排期、资源分配）
    ↓
变更实施
    ↓
变更验证
    ↓
变更关闭
```

#### 4.3.2 变更申请模板

```markdown
## 需求变更申请单

**变更编号**：CR-2026-001  
**申请日期**：2026-04-25  
**申请人**：[姓名]  
**所属部门**：[部门]

### 变更描述
[详细描述需求变更内容]

### 变更原因
[说明为什么需要变更]

### 影响范围
- [ ] 前端
- [ ] 后端
- [ ] 数据库
- [ ] 第三方集成
- [ ] 其他：________

### 预期收益
[说明变更带来的价值]

### 技术评估
- **工作量估算**：[人天]
- **技术风险**：[低/中/高]
- **实施难度**：[简单/中等/复杂]

### 审批意见
- **技术负责人**：[同意/不同意] - [意见]
- **项目经理**：[同意/不同意] - [意见]
- **客户代表**：[同意/不同意] - [意见]

### 计划排期
- **开始时间**：YYYY-MM-DD
- **完成时间**：YYYY-MM-DD
- **负责人**：[姓名]
```

#### 4.3.3 变更管理原则

1. **最小化变更**：优先考虑对现有系统影响最小的方案
2. **充分评估**：变更前必须进行充分的技术评估和风险分析
3. **文档记录**：所有变更必须记录在案，包括变更原因、影响、实施过程
4. **版本控制**：变更后的代码必须打标签，便于追溯
5. **回滚准备**：变更前必须准备回滚方案

---

### 4.4 技术支持内容

#### 4.4.1 免费支持范围（交付后3个月）

| 支持内容 | 说明 |
|---------|------|
| Bug修复 | 系统缺陷修复 |
| 部署指导 | 协助生产环境部署 |
| 配置调整 | 系统参数配置优化 |
| 性能调优 | 系统性能优化建议 |
| 使用培训 | 系统使用培训（2次） |
| 文档支持 | 技术文档答疑 |

#### 4.4.2 收费支持范围

| 支持内容 | 说明 | 计费方式 |
|---------|------|---------|
| 新功能开发 | 新增功能模块 | 按人天计费 |
| 定制化开发 | 根据客户需求定制 | 按人天计费 |
| 数据迁移 | 历史数据迁移 | 按工作量计费 |
| 系统集成 | 与第三方系统集成 | 按人天计费 |
| 长期维护 | 超过免费支持期 | 年费制 |

#### 4.4.3 知识转移计划

| 培训内容 | 时长 | 对象 | 时间 |
|---------|------|------|------|
| 系统架构培训 | 2小时 | 技术团队 | 交付后1周内 |
| 运维培训 | 2小时 | 运维团队 | 交付后1周内 |
| 管理员培训 | 2小时 | 管理员 | 交付后1周内 |
| 客服培训 | 1小时 | 客服人员 | 交付后1周内 |
| 开发培训 | 4小时 | 开发团队 | 交付后2周内 |

---

## 五、附录

### 5.1 交付检查清单

#### 5.1.1 交付前检查

- [ ] 源代码完整性检查
- [ ] 构建产物验证
- [ ] 敏感信息清理
- [ ] 配置文件模板准备
- [ ] 数据库脚本验证
- [ ] 文档完整性检查
- [ ] 演示环境测试
- [ ] 验收测试通过

#### 5.1.2 交付时检查

- [ ] 交付物打包完成
- [ ] 交付清单确认
- [ ] 演示环境就绪
- [ ] 演示脚本准备
- [ ] 技术支持团队就位
- [ ] 联系方式确认

#### 5.1.3 交付后检查

- [ ] 用户验收确认
- [ ] 问题反馈渠道建立
- [ ] 支持计划启动
- [ ] 知识转移计划执行
- [ ] 项目文档归档

---

### 5.2 交付物签收单

```
项目名称：AI智能客服系统
交付版本：MVP v1.0
交付日期：2026-04-25

交付物清单：
□ 01-源代码
□ 02-构建产物
□ 03-配置文件
□ 04-数据库
□ 05-部署文档
□ 06-验收文档
□ 07-演示材料
□ 08-技术文档
□ 09-用户手册
□ 10-第三方依赖

验收意见：
□ 验收通过
□ 验收不通过，原因：_____________________

签收人：___________ 日期：___________
交付人：___________ 日期：___________
```

---

### 5.3 联系方式汇总

| 角色 | 姓名 | 电话 | 邮箱 | 微信 |
|------|------|------|------|------|
| 项目经理 | | | | |
| 技术负责人 | | | | |
| 后端开发 | | | | |
| 前端开发 | | | | |
| 测试工程师 | | | | |
| 运维工程师 | | | | |

---

**文档结束**

> 本文档由项目团队编制，如有疑问请联系项目经理。
