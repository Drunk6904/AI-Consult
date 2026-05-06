# AI 智能客服系统 - 重构开发计划

## 文档说明

**版本**: v2.1  
**创建日期**: 2026-04-03  
**状态**: 已确认  
**技术栈**: 
- 前端：Vue 3 + Vite + Pinia + Element Plus (JavaScript, Monorepo)
- 后端：Spring Boot 3.2.x + Spring Security + JWT
- 数据库：PostgreSQL 16+ + pgvector
- 大模型：Ollama (本地) + OpenAI API (混合)
- 嵌入模型：text2vec-chinese

**开发模式**: Spec-Driven Development (规格驱动开发)

---

## 第一阶段：Monorepo 架构搭建（第 1 天）

### SPEC-001: Monorepo 基础架构

**目标**: 搭建 pnpm workspace Monorepo 架构，分离管理端和客户端应用

#### 任务清单

| 序号 | 任务 | 优先级 | 预计工时 | 状态 | Spec 文件 |
|------|------|--------|---------|------|----------|
| 1.1 | 安装 pnpm 和配置环境 | P0 | 0.5h | ✅ 已完成 | spec-001-1.md |
| 1.2 | 创建 pnpm-workspace.yaml | P0 | 1h | ✅ 已完成 | spec-001-1.md |
| 1.3 | 创建管理端应用 (apps/admin) | P0 | 2h | ✅ 已完成 | spec-001-2.md |
| 1.4 | 创建客户端应用 (apps/client) | P0 | 2h | ✅ 已完成 | spec-001-3.md |
| 1.5 | 配置共享包框架 (packages/) | P1 | 2h | ✅ 已完成 | spec-001-4.md |
| 1.6 | 配置独立构建和部署 | P1 | 1.5h | ✅ 已完成 | spec-001-5.md |

#### 详细规格

**1.1 安装 pnpm 和配置环境**
```bash
# 全局安装 pnpm
npm install -g pnpm

# 验证版本
pnpm --version  # 要求 >= 8.0

# 配置 pnpm 镜像（可选，加速下载）
pnpm config set registry https://registry.npmmirror.com
```

**1.2 创建 pnpm-workspace.yaml**
```yaml
# pnpm-workspace.yaml
packages:
  - 'apps/*'
  - 'packages/*'

catalog:
  vue: ^3.5.25
  vue-router: ^4.5.0
  pinia: ^2.3.0
  element-plus: ^2.9.0
  axios: ^1.13.6
```

**1.3 管理端应用配置**
- 目录：`apps/admin/`
- 端口：3001
- 路由：`/admin/*`
- 鉴权：需要管理员权限

**1.4 客户端应用配置**
- 目录：`apps/client/`
- 端口：3002
- 路由：`/`, `/login`, `/user`
- 鉴权：支持匿名访问

**验收标准**:
- [ ] pnpm workspace 配置正确
- [ ] 管理端和客户端可独立启动
- [ ] 共享包可被正确引用
- [ ] 构建产物独立输出

---

### SPEC-002: PostgreSQL 数据库迁移

**目标**: 从 MySQL 迁移到 PostgreSQL 16+，配置 pgvector 扩展

**前置条件**: 
- ✅ Ollama 已安装
- ✅ PostgreSQL Docker 镜像已就绪

#### 任务清单

| 序号 | 任务 | 优先级 | 预计工时 | 状态 | Spec 文件 |
|------|------|--------|---------|------|----------|
| 2.1 | 启动 PostgreSQL Docker 容器 | P0 | 0.5h | ✅ 已完成 | spec-002-1.md |
| 2.2 | 安装 pgvector 扩展 | P0 | 0.5h | ✅ 已完成 | spec-002-2.md |
| 2.3 | 创建数据库和用户 | P0 | 0.5h | ✅ 已完成 | spec-002-3.md |
| 2.4 | 创建表结构（用户、角色、权限） | P0 | 1h | ✅ 已完成 | spec-002-4.md |
| 2.5 | 创建向量数据表 | P0 | 1h | ✅ 已完成 | spec-002-5.md |
| 2.6 | 数据迁移（MySQL → PostgreSQL） | P0 | 2h | ✅ 已完成 | spec-002-6.md |
| 2.7 | 更新后端数据库配置 | P0 | 0.5h | ✅ 已完成 | spec-002-7.md |
| 2.8 | 测试数据库连接 | P0 | 1h | ✅ 已完成 | spec-002-8.md |

#### 详细规格

**2.1 启动 PostgreSQL Docker 容器**
```bash
docker run -d \
  --name ai_consult_db \
  -e POSTGRES_USER=ai_consult \
  -e POSTGRES_PASSWORD=ai_consult_123 \
  -e POSTGRES_DB=ai_consult \
  -p 5432:5432 \
  -v ai_consult_data:/var/lib/postgresql/data \
  pgvector/pgvector:pg16
```

**2.2 安装 pgvector 扩展**
```sql
-- 连接到数据库
\c ai_consult

-- 启用 pgvector 扩展
CREATE EXTENSION IF NOT EXISTS vector;

-- 验证安装
\dx
```

**2.3 创建表结构**
```sql
-- 用户表
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 角色表
CREATE TABLE roles (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(50) UNIQUE NOT NULL,
    code VARCHAR(50) UNIQUE NOT NULL,
    description TEXT
);

-- 权限表
CREATE TABLE permissions (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(100) UNIQUE NOT NULL,
    type VARCHAR(20) NOT NULL,
    path VARCHAR(255)
);

-- 向量数据表
CREATE TABLE vector_embedding (
    id BIGSERIAL PRIMARY KEY,
    document_id VARCHAR(64) NOT NULL,
    title VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    tags TEXT[],
    section VARCHAR(255),
    sort_order INTEGER NOT NULL,
    embedding vector(768),
    metadata JSONB,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT uk_document_order UNIQUE(document_id, sort_order)
);

-- 创建向量索引
CREATE INDEX idx_vector_embedding ON vector_embedding 
USING ivfflat (embedding vector_cosine_ops) WITH (lists = 100);
```

**2.6 数据迁移脚本**
```python
# migrate_mysql_to_pg.py
import pymysql
import psycopg2
from psycopg2.extras import execute_batch

# MySQL 连接
mysql_conn = pymysql.connect(
    host='localhost',
    user='root',
    password='123456',
    database='ai_consult'
)

# PostgreSQL 连接
pg_conn = psycopg2.connect(
    host='localhost',
    database='ai_consult',
    user='ai_consult',
    password='ai_consult_123'
)

# 迁移用户数据
def migrate_users():
    with mysql_conn.cursor() as mysql_cursor:
        mysql_cursor.execute("SELECT * FROM users")
        users = mysql_cursor.fetchall()
    
    with pg_conn.cursor() as pg_cursor:
        insert_sql = """
            INSERT INTO users (id, username, password, email, created_at, updated_at)
            VALUES (%s, %s, %s, %s, %s, %s)
        """
        execute_batch(pg_cursor, insert_sql, users)
    
    pg_conn.commit()
    print(f"迁移完成，共迁移 {len(users)} 个用户")
```

**验收标准**:
- [ ] PostgreSQL 容器正常运行
- [ ] pgvector 扩展启用成功
- [ ] 所有表结构创建完成
- [ ] 数据迁移成功（用户、角色、权限）
- [ ] 向量索引创建成功
- [ ] 后端可连接 PostgreSQL

---

## 第二阶段：前后端分离（第 2-3 天）

### SPEC-003: 前端路由和鉴权分离

**目标**: 实现管理端和客户端的独立路由和鉴权

#### 任务清单

| 序号 | 任务 | 优先级 | 预计工时 | 状态 | Spec 文件 |
|------|------|--------|---------|------|----------|
| 3.1 | 配置管理端路由 | P0 | 2h | ✅ 已完成 | spec-003-1.md |
| 3.2 | 配置客户端路由 | P0 | 2h | ✅ 已完成 | spec-003-2.md |
| 3.3 | 实现路由守卫 | P0 | 2h | ✅ 已完成 | spec-003-3.md |
| 3.4 | 实现权限验证 | P0 | 2h | ✅ 已完成 | spec-003-4.md |
| 3.5 | 配置跨域和代理 | P0 | 1h | ✅ 已完成 | spec-003-5.md |

#### 详细规格

**3.1 管理端路由配置**
```javascript
// apps/admin/src/router/index.js
import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/',
    name: 'Layout',
    component: () => import('@/layouts/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { requiresAuth: true, requiresAdmin: true }
      },
      {
        path: 'knowledge',
        name: 'Knowledge',
        component: () => import('@/views/Knowledge.vue'),
        meta: { requiresAuth: true, permission: 'knowledge:view' }
      }
    ]
  }
]

export const router = createRouter({
  history: createWebHistory(),
  routes
})
```

**验收标准**:
- [ ] 管理端和客户端路由独立
- [ ] 路由守卫正常工作
- [ ] 权限验证通过
- [ ] 未登录自动跳转

---

### SPEC-004: Pinia 状态管理

**目标**: 引入 Pinia 统一状态管理

#### 任务清单

| 序号 | 任务 | 优先级 | 预计工时 | 状态 | Spec 文件 |
|------|------|--------|---------|------|----------|
| 4.1 | 安装和配置 Pinia | P0 | 0.5h | ✅ 已完成 | spec-004-1.md |
| 4.2 | 创建认证 store (auth) | P0 | 1.5h | ✅ 已完成 | spec-004-2.md |
| 4.3 | 创建用户 store (user) | P0 | 1h | ✅ 已完成 | spec-004-3.md |
| 4.4 | 创建知识库 store (knowledge) | P1 | 1.5h | ⏸️ 暂缓 | spec-004-4.md |
| 4.5 | 创建聊天 store (chat) | P1 | 1.5h | ⏸️ 暂缓 | spec-004-5.md |
| 4.6 | 状态持久化配置 | P1 | 1h | ⏸️ 暂缓 | spec-004-6.md |

#### 详细规格

**4.2 认证 store**
```javascript
// apps/admin/src/stores/auth.js
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi } from '@/services/auth'

export const useAuthStore = defineStore('auth', () => {
  // State
  const token = ref(localStorage.getItem('token'))
  const user = ref(null)
  const roles = ref([])
  
  // Getters
  const isAuthenticated = computed(() => !!token.value)
  const isAdmin = computed(() => roles.value.some(r => r.code === 'ADMIN'))
  
  // Actions
  const login = async (credentials) => {
    const response = await authApi.login(credentials)
    token.value = response.token
    localStorage.setItem('token', response.token)
    await fetchUserInfo()
  }
  
  const logout = () => {
    token.value = null
    user.value = null
    roles.value = []
    localStorage.removeItem('token')
  }
  
  const fetchUserInfo = async () => {
    const userInfo = await authApi.getUserInfo()
    user.value = userInfo
    roles.value = userInfo.roles
  }
  
  return {
    token,
    user,
    roles,
    isAuthenticated,
    isAdmin,
    login,
    logout,
    fetchUserInfo
  }
})
```

**验收标准**:
- [ ] Pinia 配置正确
- [ ] 认证状态管理正常
- [ ] 状态持久化（页面刷新不丢失）
- [ ] 多个 store 协同工作

---

## 第三阶段：管理端界面开发（第 4-6 天）

### SPEC-005: 管理端核心页面

**目标**: 完成管理端核心界面开发

#### 任务清单

| 序号 | 任务 | 优先级 | 预计工时 | 状态 | Spec 文件 |
|------|------|--------|---------|------|----------|
| 5.1 | 主布局组件（Sidebar + Header） | P0 | 2h | ✅ 已完成 | spec-005-1.md |
| 5.2 | 数据统计 Dashboard | P0 | 3h | ✅ 已完成 | spec-005-2.md |
| 5.3 | 知识库管理页面 | P0 | 4h | ✅ 已完成 | spec-005-3.md |
| 5.4 | 文档详情和编辑 | P0 | 3h | ⏸️ 暂缓 | spec-005-4.md |
| 5.5 | 用户管理页面 | P1 | 2h | ✅ 已完成 | spec-005-5.md |
| 5.6 | 角色管理页面 | P1 | 2h | ✅ 已完成 | spec-005-6.md |
| 5.7 | 系统配置页面 | P1 | 2h | ✅ 已完成 | spec-005-7.md |

#### 详细规格

**5.2 Dashboard 数据统计**
```vue
<!-- apps/admin/src/views/Dashboard.vue -->
<template>
  <div class="dashboard">
    <el-row :gutter="20">
      <el-col :span="6">
        <stat-card
          title="用户数量"
          :value="stats.userCount"
          icon="user"
          color="#667eea"
        />
      </el-col>
      <el-col :span="6">
        <stat-card
          title="API 调用次数"
          :value="stats.apiCallCount"
          icon="api"
          color="#f093fb"
        />
      </el-col>
      <el-col :span="6">
        <stat-card
          title="知识库文档数"
          :value="stats.documentCount"
          icon="document"
          color="#4facfe"
        />
      </el-col>
      <el-col :span="6">
        <stat-card
          title="总字数"
          :value="formatWordCount(stats.totalWordCount)"
          icon="text"
          color="#43e97b"
        />
      </el-col>
    </el-row>
  </div>
</template>
```

**验收标准**:
- [ ] 主布局响应式
- [ ] Dashboard 数据正确显示
- [ ] 知识库管理功能完整
- [ ] 文档详情和编辑正常

---

## 第四阶段：客户端界面开发（第 7-8 天）

### SPEC-006: 客户端核心页面

**目标**: 完成客户端界面开发

#### 任务清单

| 序号 | 任务 | 优先级 | 预计工时 | 状态 | Spec 文件 |
|------|------|--------|---------|------|----------|
| 6.1 | 游客页面（空白背景） | P0 | 1h | ✅ 已完成 | spec-006-1.md |
| 6.2 | 登录/注册页面 | P0 | 2h | ✅ 已完成 | spec-006-2.md |
| 6.3 | 用户中心页面 | P0 | 2h | ✅ 已完成 | spec-006-3.md |
| 6.4 | 聊天窗口组件 | P0 | 4h | ✅ 已完成 | spec-006-4.md |
| 6.5 | 会话管理功能 | P0 | 2h | ✅ 已完成 | spec-006-5.md |
| 6.6 | 聊天记录展示 | P0 | 2h | ✅ 已完成 | spec-006-6.md |

#### 详细规格

**6.4 聊天窗口组件**
```vue
<!-- apps/client/src/components/ChatWindow.vue -->
<template>
  <div class="chat-window">
    <!-- 标题栏 -->
    <div class="chat-header">
      <div class="header-left" @click="showHistory = true">
        <icon-history />
      </div>
      <div class="header-title">智能客服</div>
      <div class="header-right" @click="$emit('close')">
        <icon-close />
      </div>
    </div>
    
    <!-- 消息展示区域 -->
    <div class="chat-messages" ref="messagesContainer">
      <div 
        v-for="message in messages" 
        :key="message.id"
        class="message-item"
        :class="message.sender === 'ai' ? 'message-ai' : 'message-user'"
      >
        <div class="message-bubble">
          {{ message.content }}
        </div>
      </div>
    </div>
    
    <!-- 输入区域 -->
    <div class="chat-input-area">
      <textarea 
        v-model="inputMessage"
        placeholder="请输入您的问题..."
        @keydown.enter.exact.prevent="sendMessage"
      />
      <button @click="sendMessage">发送</button>
    </div>
  </div>
</template>
```

**验收标准**:
- [ ] 游客页面简洁
- [ ] 登录注册功能正常
- [ ] 聊天窗口 UI 美观
- [ ] 消息发送接收正常
- [ ] 会话管理完整

---

## 第五阶段：后端架构优化（第 9-10 天）

### SPEC-007: 后端代码重构

**目标**: 优化后端代码结构，添加 DTO/VO 层

#### 任务清单

| 序号 | 任务 | 优先级 | 预计工时 | 状态 | Spec 文件 |
|------|------|--------|---------|------|----------|
| 7.1 | 创建 DTO 包结构 | P0 | 1h | ✅ 已完成 | spec-007-1.md |
| 7.2 | 创建 VO 包结构 | P0 | 1h | ✅ 已完成 | spec-007-2.md |
| 7.3 | 统一响应格式 | P0 | 1h | ✅ 已完成 | spec-007-3.md |
| 7.4 | 全局异常处理 | P0 | 2h | ✅ 已完成 | spec-007-4.md |
| 7.5 | 代码重构（Controller → Service） | P0 | 4h | ✅ 已完成 | spec-007-5.md |

#### 详细规格

**7.3 统一响应格式**
```java
// ai_consult_backend/src/main/java/com/zhuofeng/ai_consult_backend/dto/ApiResponse.java
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ApiResponse<T> {
    private boolean success;
    private String code;
    private String message;
    private T data;
    private Long timestamp;
    
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, "200", "success", data, System.currentTimeMillis());
    }
    
    public static <T> ApiResponse<T> error(String code, String message) {
        return new ApiResponse<>(false, code, message, null, System.currentTimeMillis());
    }
}
```

**验收标准**:
- [ ] DTO/VO 结构清晰
- [ ] 统一响应格式
- [ ] 全局异常处理正常
- [ ] 代码分层合理

---

## 第六阶段：人工客服和系统配置（第 11-12 天）

### SPEC-008: 人工客服功能

**目标**: 实现完整的人工客服功能

#### 任务清单

| 序号 | 任务 | 优先级 | 预计工时 | 状态 | Spec 文件 |
|------|------|--------|---------|------|----------|
| 8.1 | WebSocket 配置 | P0 | 2h | 待开始 | spec-008-1.md |
| 8.2 | 人工客服请求接口 | P0 | 2h | 待开始 | spec-008-2.md |
| 8.3 | 客服抢单功能 | P0 | 2h | 待开始 | spec-008-3.md |
| 8.4 | 聊天记录合并展示 | P0 | 3h | 待开始 | spec-008-4.md |
| 8.5 | 管理端人工客服页面 | P0 | 3h | 待开始 | spec-008-5.md |

#### 详细规格

**8.1 WebSocket 配置**
```java
// ai_consult_backend/src/main/java/com/zhuofeng/ai_consult_backend/config/WebSocketConfig.java
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    
    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        config.enableSimpleBroker("/topic", "/queue");
        config.setApplicationDestinationPrefixes("/app");
    }
    
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")
                .withSockJS();
    }
}
```

**验收标准**:
- [ ] WebSocket 连接正常
- [ ] 实时消息推送正常
- [ ] 抢单功能正常
- [ ] 聊天记录合并展示

---

### SPEC-009: 系统配置页面

**目标**: 实现完整的系统配置管理

#### 任务清单

| 序号 | 任务 | 优先级 | 预计工时 | 状态 | Spec 文件 |
|------|------|--------|---------|------|----------|
| 9.1 | 系统配置后端接口 | P0 | 3h | 待开始 | spec-009-1.md |
| 9.2 | 数据库配置页面 | P0 | 2h | 待开始 | spec-009-2.md |
| 9.3 | LLM 配置页面 | P0 | 2h | 待开始 | spec-009-3.md |
| 9.4 | 嵌入模型配置页面 | P0 | 2h | 待开始 | spec-009-4.md |
| 9.5 | 文档处理配置页面 | P0 | 2h | 待开始 | spec-009-5.md |
| 9.6 | RAG 配置页面 | P0 | 2h | 待开始 | spec-009-6.md |
| 9.7 | 配置热更新功能 | P1 | 2h | 待开始 | spec-009-7.md |

**验收标准**:
- [ ] 所有配置项可配置
- [ ] 配置持久化到数据库
- [ ] 配置热更新正常
- [ ] 配置变更日志记录

---

## 第七阶段：测试和部署（第 13-14 天）

### SPEC-010: 测试和部署

**目标**: 完成系统测试和部署

#### 任务清单

| 序号 | 任务 | 优先级 | 预计工时 | 状态 | Spec 文件 |
|------|------|--------|---------|------|----------|
| 10.1 | 单元测试编写 | P0 | 4h | ✅ 已完成 (测试基础设施 + 聊天模块 + 人工客服模块 + 知识库模块 + WebSocket 模块 + 健康检查模块) | spec-010-1.md |
| 10.7 | 文档处理工作流 TXT 转换修复 | P0 | 1h | ✅ 已完成 | - |
| 10.8 | 数据库初始化逻辑优化 | P0 | 2h | ✅ 已完成 | - |
| 10.2 | 集成测试 | P0 | 3h | ✅ 已完成 (KnowledgeController, HealthController, WebSocketController) | spec-010-2.md |
| 10.3 | 性能测试 | P0 | 2h | 待开始 | spec-010-3.md |
| 10.4 | Docker 部署配置 | P0 | 2h | 待开始 | spec-010-4.md |
| 10.5 | 生产环境部署 | P0 | 2h | 待开始 | spec-010-5.md |
| 10.6 | 用户验收测试 | P0 | 2h | 待开始 | spec-010-6.md |

**验收标准**:
- [ ] 单元测试覆盖率 > 80%
- [ ] 集成测试通过
- [ ] 性能测试达标
- [ ] Docker 部署成功
- [ ] 生产环境运行正常
- [ ] 用户验收通过

---

## 里程碑和验收

| 里程碑 | 时间 | 交付物 | 验收标准 |
|--------|------|--------|---------|
| Monorepo 搭建完成 | 第 1 天 | pnpm workspace 配置完成 | 管理端和客户端可独立运行 |
| 数据库迁移完成 | 第 1 天 | PostgreSQL 正常运行 | 数据完整，连接正常 |
| 前后端分离完成 | 第 3 天 | 独立的前端应用 | 路由独立，鉴权正常 |
| 管理端上线 | 第 6 天 | 完整的管理端界面 | 功能完整，UI 统一 |
| 客户端上线 | 第 8 天 | 完整的客户端界面 | 聊天功能正常 |
| 后端重构完成 | 第 10 天 | 优化后的后端代码 | 代码分层合理，异常处理完善 |
| 人工客服完成 | 第 12 天 | WebSocket 实时推送 | 抢单功能正常 |
| 系统配置完成 | 第 12 天 | 完整配置管理 | 热更新正常 |
| 整体上线 | 第 14 天 | 完整系统 | 所有功能验收通过 |

---

## 风险管理

| 风险 | 概率 | 影响 | 应对措施 |
|------|------|------|---------|
| Monorepo 复杂度高 | 中 | 中 | 分步实施，提供示例 |
| 数据迁移失败 | 低 | 高 | 完整备份，回滚方案 |
| WebSocket 兼容性问题 | 中 | 中 | 降级方案（HTTP 轮询） |
| 性能不达标 | 中 | 高 | 性能优化，缓存策略 |

---

**文档维护**:
- 每日更新任务状态
- 完成后标记实际完成时间
- 记录遇到的问题和解决方案

**下一步行动**:
1. 开始 SPEC-001: Monorepo 基础架构搭建
2. 创建第一个 Spec 文件：spec-001-1.md

---

## 第八阶段：AI 聊天日志记录与数据洞察（第 15 天）

### SPEC-011: AI 聊天日志记录与数据洞察

**目标**: 实现题目要求的"全量记录咨询日志"和"数据洞察"功能

#### 任务清单

| 序号 | 任务 | 优先级 | 预计工时 | 状态 | Spec 文件 |
|------|------|--------|---------|------|----------|
| 11.1 | ChatMessage 模型扩展 (confidence, channel) | P0 | 1h | ✅ 已完成 | chat-analytics-personalization/spec.md |
| 11.2 | ChatController 消息保存逻辑 | P0 | 2h | ✅ 已完成 | chat-analytics-personalization/spec.md |
| 11.3 | User 模型扩展 (profile 字段) | P0 | 1h | ✅ 已完成 | chat-analytics-personalization/spec.md |
| 11.4 | DifyService 用户画像注入 | P0 | 2h | ✅ 已完成 | chat-analytics-personalization/spec.md |
| 11.5 | AnalyticsService 统计服务 | P0 | 2h | ✅ 已完成 | chat-analytics-personalization/spec.md |
| 11.6 | AnalyticsController 接口 | P0 | 1h | ✅ 已完成 | chat-analytics-personalization/spec.md |
| 11.7 | 前端 Analytics.vue 数据看板 | P0 | 3h | ✅ 已完成 | chat-analytics-personalization/spec.md |
| 11.8 | 路由和菜单更新 | P0 | 0.5h | ✅ 已完成 | chat-analytics-personalization/spec.md |

**验收标准**:
- [x] AI 聊天消息持久化到数据库
- [x] 用户画像存储和注入
- [x] 数据统计接口正常工作
- [x] 管理端数据看板可视化

**题目要求验收**:
| 要求 | 状态 | 实现方式 |
|------|------|----------|
| 1. 知识库搭建 | ✅ | Dify Workflow 已集成 |
| 2. Web 多渠道接入 | ✅ | 后端 → Dify Workflow 链路 |
| 3. 权限分级 | ✅ | JWT + 双 Workflow 路由 |
| 4. 个性化服务 | ✅ | 用户画像 JSON + Workflow inputs 注入 |
| 5. 数据洞察 | ✅ | 日志记录 + 统计接口 + 可视化页面 |

---

## 第九阶段：历史记录功能（第 16 天）

### SPEC-012: 历史记录列表页面

**目标**: 实现客户端历史记录列表页面，支持会话列表展示、分页加载、时间筛选和关键词搜索

#### 任务清单

| 序号 | 任务 | 优先级 | 预计工时 | 状态 | Spec 文件 |
|------|------|--------|---------|------|----------|
| 12.1 | 创建 HistoryList.vue 页面 | P0 | 2h | ✅ 已完成 | - |
| 12.2 | 实现会话列表展示 | P0 | 1h | ✅ 已完成 | - |
| 12.3 | 实现分页加载 | P0 | 1h | ✅ 已完成 | - |
| 12.4 | 添加加载状态和空状态处理 | P0 | 0.5h | ✅ 已完成 | - |
| 12.5 | 支持按时间筛选 | P0 | 1h | ✅ 已完成 | - |
| 12.6 | 支持关键词搜索 | P0 | 1h | ✅ 已完成 | - |
| 12.7 | 更新路由配置 | P0 | 0.5h | ✅ 已完成 | - |

**验收标准**:
- [x] 历史记录列表页面正常显示
- [x] 会话列表展示标题、时间、消息数
- [x] 分页加载功能正常
- [x] 加载状态和空状态正确显示
- [x] 时间筛选（今天/本周/本月/全部）功能正常
- [x] 关键词搜索功能正常
- [x] 列表项点击跳转到详情页

---

## 第十阶段：订单和服务记录功能（第 17 天）

### SPEC-013: 订单和服务记录管理

**目标**: 实现订单和服务记录的 CRUD 功能，并集成到 AI 对话个性化服务

#### 任务清单

| 序号 | 任务 | 优先级 | 预计工时 | 状态 | Spec 文件 |
|------|------|--------|---------|------|----------|
| 13.1 | Order 模型创建 | P0 | 1h | ✅ 已完成 | personalization-order-service/spec.md |
| 13.2 | OrderRepository 创建 | P0 | 0.5h | ✅ 已完成 | personalization-order-service/spec.md |
| 13.3 | OrderService 创建 | P0 | 1.5h | ✅ 已完成 | personalization-order-service/spec.md |
| 13.4 | OrderController 创建 | P0 | 1h | ✅ 已完成 | personalization-order-service/spec.md |
| 13.5 | ServiceRecord 模型创建 | P0 | 1h | ✅ 已完成 | personalization-order-service/spec.md |
| 13.6 | ServiceRecordRepository 创建 | P0 | 0.5h | ✅ 已完成 | personalization-order-service/spec.md |
| 13.7 | ServiceRecordService 创建 | P0 | 1.5h | ✅ 已完成 | personalization-order-service/spec.md |
| 13.8 | ServiceRecordController 创建 | P0 | 1h | ✅ 已完成 | personalization-order-service/spec.md |
| 13.9 | DifyService 集成订单和服务记录 | P0 | 2h | ✅ 已完成 | personalization-order-service/spec.md |
| 13.10 | 管理端订单管理页面 | P0 | 2h | ✅ 已完成 | personalization-order-service/spec.md |
| 13.11 | 客户端我的订单页面 | P0 | 2h | ✅ 已完成 | personalization-order-service/spec.md |
| 13.12 | 客户端我的服务记录页面 | P0 | 2h | ✅ 已完成 | personalization-order-service/spec.md |
| 13.13 | 路由和菜单更新 | P0 | 0.5h | ✅ 已完成 | personalization-order-service/spec.md |
| 13.14 | CORS 配置修复 | P0 | 1h | ✅ 已完成 | - |

**验收标准**:
- [x] Order 和 ServiceRecord 模型正确
- [x] CRUD 接口正常工作
- [x] AI 对话注入订单和服务记录信息
- [x] 管理端订单管理页面正常
- [x] 客户端订单和服务记录页面正常

---

**文档维护**:
- 每日更新任务状态
- 完成后标记实际完成时间
- 记录遇到的问题和解决方案

**下一步行动**:
1. 继续测试订单和服务记录功能
2. 修复发现的 bug

---

## 第十一阶段：管理端用户管理模块完善（第 18 天）

### SPEC-014: 用户管理模块完善

**目标**: 完善管理端用户管理模块，实现后端用户CRUD接口和前端对接

#### 任务清单

| 序号 | 任务 | 优先级 | 预计工时 | 状态 | Spec 文件 |
|------|------|--------|---------|------|----------|
| 14.1 | 后端 UserRepository 添加分页查询 | P0 | 0.5h | ✅ 已完成 | - |
| 14.2 | 后端 UserService 添加分页和创建用户角色支持 | P0 | 1h | ✅ 已完成 | - |
| 14.3 | 后端 UserController 完善CRUD接口 | P0 | 1.5h | ✅ 已完成 | - |
| 14.4 | 前端 userService.js 添加完整CRUD API | P0 | 0.5h | ✅ 已完成 | - |
| 14.5 | 前端 Users.vue 对接真实API | P0 | 2h | ✅ 已完成 | - |

**验收标准**:
- [x] 用户列表支持分页、搜索、状态筛选
- [x] 添加用户对话框（含角色选择）
- [x] 编辑用户对话框（含角色选择）
- [x] 删除用户确认
- [x] 启用/禁用用户切换
- [x] 用户详情查看（基本信息、角色权限信息）
- [x] 密码创建时 BCrypt 加密
- [x] 后端接口使用 ApiResponse/PageResult 统一响应格式
- [x] 后端接口添加 @PreAuthorize("hasRole('ADMIN')") 权限控制

---

## 第十二阶段：客服状态管理功能（第 19 天）

### SPEC-015: 客服状态管理

**目标**: 实现客服状态管理功能，包括状态更新、在线客服列表和负载信息

#### 任务清单

| 序号 | 任务 | 优先级 | 预计工时 | 状态 | Spec 文件 |
|------|------|--------|---------|------|----------|
| 15.1 | 创建 AgentStatusService 服务类 | P0 | 1h | ✅ 已完成 | - |
| 15.2 | 添加客服状态更新接口 PUT /agents/status | P0 | 0.5h | ✅ 已完成 | - |
| 15.3 | 添加在线客服列表接口 GET /agents/online | P0 | 0.5h | ✅ 已完成 | - |
| 15.4 | 添加客服负载信息接口 GET /agents/workload | P0 | 0.5h | ✅ 已完成 | - |

**验收标准**:
- [x] AgentStatusService 包含 updateStatus, getOnlineAgents, getLeastBusyAgent 等方法
- [x] 客服更新状态接口正常工作，支持 ONLINE/OFFLINE/BUSY 状态
- [x] 在线客服列表返回所有状态为 ONLINE 的客服
- [x] 客服负载信息返回当前并发数和最大并发数
- [x] 所有接口添加 AGENT 权限控制

---

## 第十三阶段：客服工作台增强功能（第 20 天）

### SPEC-016: 客服工作台增强

**目标**: 在管理端客服工作台页面添加状态切换、在线客服列表和会话转接功能

#### 任务清单

| 序号 | 任务 | 优先级 | 预计工时 | 状态 | Spec 文件 |
|------|------|--------|---------|------|----------|
| 16.1 | 管理端添加客服状态切换组件（在线/忙碌/离线） | P0 | 1h | ✅ 已完成 | - |
| 16.2 | 显示当前在线客服列表及负载信息 | P0 | 1h | ✅ 已完成 | - |
| 16.3 | 实现会话转接功能（选择目标客服，转接会话） | P0 | 2h | ✅ 已完成 | - |
| 16.4 | 后端添加会话转接接口 POST /transfer/{recordId} | P0 | 1h | ✅ 已完成 | - |

**验收标准**:
- [x] 客服状态切换使用 el-radio-group，支持 ONLINE/BUSY/OFFLINE
- [x] 在线客服列表显示客服ID和负载比例（currentConcurrent/maxConcurrent）
- [x] 负载进度条根据负载百分比显示不同颜色
- [x] 转接对话框显示可转接的在线客服（排除当前客服自己）
- [x] 转接后更新 TransferRecord 的 toAgentId
- [x] 转接后减少原客服 currentConcurrent，增加目标客服 currentConcurrent
- [x] 转接后发送系统消息通知双方
- [x] 通过WebSocket推送转接通知

---
