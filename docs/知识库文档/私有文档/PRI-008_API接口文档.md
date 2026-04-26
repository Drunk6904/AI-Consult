# PRI-008 API接口文档

> **文档编号**: PRI-008  
> **文档名称**: API接口文档  
> **文档类型**: 技术文档  
> **访问权限**: 私有（登录后可访问）  
> **创建日期**: 2026-04-25  
> **最后更新**: 2026-04-25  
> **适用对象**: 开发人员、技术集成人员、系统管理员

---

## 1. 文档概述

本文档提供AI智能客服系统完整的API接口说明，包含所有可用的RESTful接口、WebSocket接口、认证方式、请求/响应格式、错误码定义等。

本文档适用于系统二次开发、前端对接、第三方系统集成等场景。

---

## 2. 基础信息

### 2.1 接口地址

| 环境 | Base URL | 说明 |
|------|----------|------|
| 开发环境 | http://localhost:8080/api | 本地开发使用 |
| 测试环境 | https://test-api.example.com/api | 测试环境 |
| 生产环境 | https://api.example.com/api | 生产环境 |

### 2.2 请求格式

- **Content-Type**: application/json
- **字符编码**: UTF-8
- **请求方法**: GET / POST / PUT / DELETE / PATCH
- **响应格式**: JSON

### 2.3 通用响应格式

```json
{
  "code": 200,
  "message": "success",
  "data": {},
  "timestamp": 1714003200000
}
```

| 字段 | 类型 | 说明 |
|------|------|------|
| code | Integer | 响应状态码，200表示成功 |
| message | String | 响应消息 |
| data | Object | 响应数据，具体结构见各接口说明 |
| timestamp | Long | 响应时间戳（毫秒） |

### 2.4 分页请求格式

```json
{
  "page": 1,
  "size": 10,
  "sort": "createTime",
  "order": "desc"
}
```

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| page | Integer | 否 | 页码，从1开始，默认1 |
| size | Integer | 否 | 每页数量，默认10，最大100 |
| sort | String | 否 | 排序字段 |
| order | String | 否 | 排序方向：asc/desc，默认desc |

### 2.5 分页响应格式

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [],
    "total": 100,
    "page": 1,
    "size": 10,
    "pages": 10
  }
}
```

| 字段 | 类型 | 说明 |
|------|------|------|
| records | Array | 当前页数据列表 |
| total | Long | 总记录数 |
| page | Integer | 当前页码 |
| size | Integer | 每页数量 |
| pages | Integer | 总页数 |

---

## 3. 认证接口

### 3.1 用户登录

**接口路径**: `POST /auth/login`

**请求体**:

```json
{
  "username": "admin",
  "password": "Admin@123456"
}
```

**响应示例**:

```json
{
  "code": 200,
  "message": "登录成功",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "expiresIn": 7200,
    "user": {
      "id": "u001",
      "username": "admin",
      "email": "admin@example.com",
      "phone": "13800138000",
      "roles": ["ADMIN"],
      "permissions": ["user:*", "kb:*", "order:*"]
    }
  }
}
```

**错误码**:

| code | message | 说明 |
|------|---------|------|
| 401 | 用户名或密码错误 | 用户名或密码不正确 |
| 403 | 账号已被禁用 | 账号状态异常 |
| 429 | 登录尝试次数过多 | 触发安全限制 |

### 3.2 刷新Token

**接口路径**: `POST /auth/refresh`

**请求头**: `Authorization: Bearer <refreshToken>`

**响应示例**:

```json
{
  "code": 200,
  "message": "刷新成功",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "expiresIn": 7200
  }
}
```

### 3.3 用户注册

**接口路径**: `POST /auth/register`

**请求体**:

```json
{
  "username": "newuser",
  "password": "User@123456",
  "email": "user@example.com",
  "phone": "13900139000",
  "companyName": "示例公司"
}
```

**响应示例**:

```json
{
  "code": 200,
  "message": "注册成功",
  "data": {
    "id": "u010",
    "username": "newuser",
    "email": "user@example.com",
    "phone": "13900139000",
    "status": "ACTIVE",
    "createTime": "2026-04-25T10:30:00"
  }
}
```

### 3.4 退出登录

**接口路径**: `POST /auth/logout`

**请求头**: `Authorization: Bearer <token>`

**响应示例**:

```json
{
  "code": 200,
  "message": "退出成功"
}
```

---

## 4. 用户管理接口

### 4.1 获取用户列表

**接口路径**: `GET /users`

**请求头**: `Authorization: Bearer <token>` (需要ADMIN权限)

**查询参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| page | Integer | 否 | 页码，默认1 |
| size | Integer | 否 | 每页数量，默认10 |
| username | String | 否 | 用户名模糊搜索 |
| email | String | 否 | 邮箱模糊搜索 |
| status | String | 否 | 用户状态：ACTIVE/INACTIVE |

**响应示例**:

```json
{
  "code": 200,
  "data": {
    "records": [
      {
        "id": "u001",
        "username": "admin",
        "email": "admin@example.com",
        "phone": "13800138000",
        "status": "ACTIVE",
        "roles": ["ADMIN"],
        "lastLoginTime": "2026-04-25T09:00:00",
        "createTime": "2026-01-01T00:00:00"
      }
    ],
    "total": 50,
    "page": 1,
    "size": 10,
    "pages": 5
  }
}
```

### 4.2 获取用户详情

**接口路径**: `GET /users/{userId}`

**请求头**: `Authorization: Bearer <token>`

**响应示例**:

```json
{
  "code": 200,
  "data": {
    "id": "u001",
    "username": "admin",
    "email": "admin@example.com",
    "phone": "13800138000",
    "status": "ACTIVE",
    "roles": ["ADMIN"],
    "permissions": ["user:*", "kb:*", "order:*"],
    "lastLoginTime": "2026-04-25T09:00:00",
    "createTime": "2026-01-01T00:00:00",
    "updateTime": "2026-04-25T09:00:00"
  }
}
```

### 4.3 创建用户

**接口路径**: `POST /users`

**请求头**: `Authorization: Bearer <token>` (需要ADMIN权限)

**请求体**:

```json
{
  "username": "newuser",
  "password": "User@123456",
  "email": "user@example.com",
  "phone": "13900139000",
  "roles": ["USER"],
  "status": "ACTIVE"
}
```

### 4.4 更新用户

**接口路径**: `PUT /users/{userId}`

**请求头**: `Authorization: Bearer <token>` (需要ADMIN权限)

**请求体**:

```json
{
  "email": "newemail@example.com",
  "phone": "13900139001",
  "roles": ["USER", "AGENT"]
}
```

### 4.5 删除用户

**接口路径**: `DELETE /users/{userId}`

**请求头**: `Authorization: Bearer <token>` (需要ADMIN权限)

**响应示例**:

```json
{
  "code": 200,
  "message": "用户删除成功"
}
```

### 4.6 修改密码

**接口路径**: `PUT /users/password`

**请求头**: `Authorization: Bearer <token>`

**请求体**:

```json
{
  "oldPassword": "OldPassword@123",
  "newPassword": "NewPassword@456"
}
```

---

## 5. AI对话接口

### 5.1 发送消息

**接口路径**: `POST /chat/messages`

**请求头**: `Authorization: Bearer <token>`

**请求体**:

```json
{
  "content": "如何开通高级版？",
  "conversationId": "conv001"
}
```

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| content | String | 是 | 用户消息内容 |
| conversationId | String | 否 | 会话ID，不传则创建新会话 |

**响应示例**:

```json
{
  "code": 200,
  "data": {
    "id": "msg001",
    "conversationId": "conv001",
    "content": "您好！开通高级版非常简单，请按以下步骤操作...",
    "role": "ASSISTANT",
    "sources": [
      {
        "documentId": "doc001",
        "title": "产品版本与定价",
        "score": 0.92
      }
    ],
    "createTime": "2026-04-25T10:00:00"
  }
}
```

### 5.2 获取会话列表

**接口路径**: `GET /chat/conversations`

**请求头**: `Authorization: Bearer <token>`

**查询参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| page | Integer | 否 | 页码，默认1 |
| size | Integer | 否 | 每页数量，默认20 |

**响应示例**:

```json
{
  "code": 200,
  "data": {
    "records": [
      {
        "id": "conv001",
        "title": "如何开通高级版",
        "messageCount": 5,
        "lastMessageTime": "2026-04-25T10:00:00",
        "createTime": "2026-04-25T09:00:00"
      }
    ],
    "total": 20,
    "page": 1,
    "size": 20,
    "pages": 1
  }
}
```

### 5.3 获取会话消息

**接口路径**: `GET /chat/conversations/{conversationId}/messages`

**请求头**: `Authorization: Bearer <token>`

**查询参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| page | Integer | 否 | 页码，默认1 |
| size | Integer | 否 | 每页数量，默认50 |

**响应示例**:

```json
{
  "code": 200,
  "data": {
    "records": [
      {
        "id": "msg001",
        "content": "如何开通高级版？",
        "role": "USER",
        "createTime": "2026-04-25T09:58:00"
      },
      {
        "id": "msg002",
        "content": "您好！开通高级版非常简单...",
        "role": "ASSISTANT",
        "sources": [],
        "createTime": "2026-04-25T09:58:05"
      }
    ],
    "total": 10,
    "page": 1,
    "size": 50,
    "pages": 1
  }
}
```

### 5.4 删除会话

**接口路径**: `DELETE /chat/conversations/{conversationId}`

**请求头**: `Authorization: Bearer <token>`

**响应示例**:

```json
{
  "code": 200,
  "message": "会话删除成功"
}
```

### 5.5 转人工服务

**接口路径**: `POST /chat/conversations/{conversationId}/transfer`

**请求头**: `Authorization: Bearer <token>`

**请求体**:

```json
{
  "reason": "问题复杂，需要人工帮助",
  "priority": "NORMAL"
}
```

**响应示例**:

```json
{
  "code": 200,
  "message": "转人工服务成功",
  "data": {
    "ticketId": "ticket001",
    "estimatedWaitTime": 300,
    "queuePosition": 2
  }
}
```

---

## 6. 知识库管理接口

### 6.1 获取文档列表

**接口路径**: `GET /knowledge/documents`

**请求头**: `Authorization: Bearer <token>`

**查询参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| page | Integer | 否 | 页码，默认1 |
| size | Integer | 否 | 每页数量，默认10 |
| type | String | 否 | 文档类型：PUBLIC/PRIVATE |
| keyword | String | 否 | 关键词搜索 |
| category | String | 否 | 文档分类 |

**响应示例**:

```json
{
  "code": 200,
  "data": {
    "records": [
      {
        "id": "doc001",
        "title": "产品版本与定价",
        "type": "PUBLIC",
        "category": "产品介绍",
        "status": "PUBLISHED",
        "wordCount": 3500,
        "createTime": "2026-04-01T00:00:00",
        "updateTime": "2026-04-20T00:00:00"
      }
    ],
    "total": 13,
    "page": 1,
    "size": 10,
    "pages": 2
  }
}
```

### 6.2 创建文档

**接口路径**: `POST /knowledge/documents`

**请求头**: `Authorization: Bearer <token>` (需要ADMIN/AGENT权限)

**请求体**:

```json
{
  "title": "新功能使用指南",
  "content": "本文档介绍如何使用新功能...",
  "type": "PRIVATE",
  "category": "操作指南",
  "tags": ["新功能", "指南"],
  "status": "DRAFT"
}
```

### 6.3 更新文档

**接口路径**: `PUT /knowledge/documents/{documentId}`

**请求头**: `Authorization: Bearer <token>` (需要ADMIN/AGENT权限)

**请求体**:

```json
{
  "title": "新功能使用指南v2",
  "content": "更新后的内容...",
  "category": "操作指南",
  "tags": ["新功能", "指南", "v2"]
}
```

### 6.4 删除文档

**接口路径**: `DELETE /knowledge/documents/{documentId}`

**请求头**: `Authorization: Bearer <token>` (需要ADMIN权限)

### 6.5 发布文档

**接口路径**: `POST /knowledge/documents/{documentId}/publish`

**请求头**: `Authorization: Bearer <token>` (需要ADMIN/AGENT权限)

### 6.6 批量上传文档

**接口路径**: `POST /knowledge/documents/batch`

**请求头**: `Authorization: Bearer <token>` (需要ADMIN/AGENT权限)

**Content-Type**: multipart/form-data

**表单参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| files | File[] | 是 | 文件列表，支持PDF/Word/TXT/Markdown |
| type | String | 是 | 文档类型：PUBLIC/PRIVATE |
| category | String | 否 | 文档分类 |

---

## 7. 订单管理接口

### 7.1 获取订单列表

**接口路径**: `GET /orders`

**请求头**: `Authorization: Bearer <token>`

**查询参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| page | Integer | 否 | 页码，默认1 |
| size | Integer | 否 | 每页数量，默认10 |
| status | String | 否 | 订单状态：PENDING/PAID/COMPLETED/CANCELLED/REFUNDED |
| startDate | String | 否 | 开始日期，格式：YYYY-MM-DD |
| endDate | String | 否 | 结束日期，格式：YYYY-MM-DD |

**响应示例**:

```json
{
  "code": 200,
  "data": {
    "records": [
      {
        "id": "order001",
        "orderNo": "ORD202604250001",
        "userId": "u001",
        "product": "高级版",
        "amount": 299.00,
        "status": "PAID",
        "paymentMethod": "ALIPAY",
        "createTime": "2026-04-25T10:00:00",
        "payTime": "2026-04-25T10:05:00"
      }
    ],
    "total": 100,
    "page": 1,
    "size": 10,
    "pages": 10
  }
}
```

### 7.2 创建订单

**接口路径**: `POST /orders`

**请求头**: `Authorization: Bearer <token>`

**请求体**:

```json
{
  "productId": "prod002",
  "quantity": 1,
  "paymentMethod": "ALIPAY",
  "couponCode": "DISCOUNT20"
}
```

**响应示例**:

```json
{
  "code": 200,
  "data": {
    "id": "order002",
    "orderNo": "ORD202604250002",
    "amount": 299.00,
    "discountAmount": 20.00,
    "finalAmount": 279.00,
    "status": "PENDING",
    "paymentUrl": "https://pay.example.com/...",
    "expireTime": "2026-04-25T10:30:00"
  }
}
```

### 7.3 查询订单详情

**接口路径**: `GET /orders/{orderId}`

**请求头**: `Authorization: Bearer <token>`

### 7.4 取消订单

**接口路径**: `POST /orders/{orderId}/cancel`

**请求头**: `Authorization: Bearer <token>`

**请求体**:

```json
{
  "reason": "不需要了"
}
```

### 7.5 申请退款

**接口路径**: `POST /orders/{orderId}/refund`

**请求头**: `Authorization: Bearer <token>`

**请求体**:

```json
{
  "reason": "服务未使用",
  "amount": 279.00
}
```

---

## 8. WebSocket接口

### 8.1 连接地址

```
ws://localhost:8080/ws/chat?token=<your_token>
wss://api.example.com/ws/chat?token=<your_token>
```

### 8.2 消息格式

**客户端发送消息**:

```json
{
  "type": "MESSAGE",
  "content": "你好，我想咨询一下...",
  "conversationId": "conv001"
}
```

**服务端推送消息**:

```json
{
  "type": "MESSAGE",
  "content": "您好！很高兴为您服务...",
  "messageId": "msg001",
  "role": "ASSISTANT",
  "isEnd": true
}
```

### 8.3 消息类型

| 类型 | 方向 | 说明 |
|------|------|------|
| MESSAGE | 双向 | 聊天消息 |
| TYPING | 服务端→客户端 | 输入中状态 |
| HEARTBEAT | 双向 | 心跳包 |
| ERROR | 服务端→客户端 | 错误消息 |

### 8.4 心跳机制

- 客户端每30秒发送一次HEARTBEAT
- 服务端收到后立即返回HEARTBEAT
- 60秒未收到心跳包则断开连接

---

## 9. 数据统计接口

### 9.1 获取对话统计

**接口路径**: `GET /stats/chat`

**请求头**: `Authorization: Bearer <token>` (需要ADMIN权限)

**查询参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| startDate | String | 是 | 开始日期 |
| endDate | String | 是 | 结束日期 |
| groupBy | String | 否 | 分组维度：day/week/month |

**响应示例**:

```json
{
  "code": 200,
  "data": {
    "totalConversations": 5000,
    "totalMessages": 25000,
    "avgMessagesPerConversation": 5.0,
    "aiResponseRate": 0.85,
    "transferToHumanRate": 0.15,
    "avgResponseTime": 2.5,
    "userSatisfaction": 4.5,
    "dailyStats": [
      {
        "date": "2026-04-01",
        "conversations": 200,
        "messages": 1000,
        "aiResponseRate": 0.85
      }
    ]
  }
}
```

### 9.2 获取订单统计

**接口路径**: `GET /stats/orders`

**请求头**: `Authorization: Bearer <token>` (需要ADMIN权限)

### 9.3 获取用户统计

**接口路径**: `GET /stats/users`

**请求头**: `Authorization: Bearer <token>` (需要ADMIN权限)

---

## 10. 错误码说明

### 10.1 业务错误码

| code | message | 说明 |
|------|---------|------|
| 200 | success | 成功 |
| 400 | 请求参数错误 | 参数格式不正确 |
| 401 | 未授权 | 未登录或Token无效 |
| 403 | 权限不足 | 无权访问该资源 |
| 404 | 资源不存在 | 请求的资源不存在 |
| 409 | 资源冲突 | 数据已存在 |
| 429 | 请求过于频繁 | 触发限流 |
| 500 | 服务器内部错误 | 系统异常 |
| 503 | 服务不可用 | 系统维护中 |

### 10.2 业务错误码

| code | message | 说明 |
|------|---------|------|
| 1001 | 用户名已存在 | 注册时用户名已被使用 |
| 1002 | 邮箱已存在 | 注册时邮箱已被使用 |
| 1003 | 密码格式不正确 | 密码不符合要求 |
| 2001 | 会话不存在 | 指定的会话ID不存在 |
| 2002 | AI服务异常 | LLM调用失败 |
| 3001 | 文档不存在 | 指定的文档ID不存在 |
| 3002 | 文档格式不支持 | 上传的文档格式不被支持 |
| 4001 | 订单已过期 | 订单超过支付时间 |
| 4002 | 订单状态不允许此操作 | 当前状态无法执行该操作 |

---

## 11. SDK使用示例

### 11.1 JavaScript SDK

```javascript
import { AIServiceClient } from '@example/ai-service-sdk';

const client = new AIServiceClient({
  baseUrl: 'https://api.example.com/api',
  token: 'your_token_here'
});

// 发送消息
const response = await client.sendMessage({
  content: '如何开通高级版？',
  conversationId: 'conv001'
});

console.log(response.data.content);

// 获取订单列表
const orders = await client.getOrders({
  page: 1,
  size: 10,
  status: 'PAID'
});

console.log(orders.data.records);
```

### 11.2 Python SDK

```python
from ai_service_sdk import AIServiceClient

client = AIServiceClient(
    base_url='https://api.example.com/api',
    token='your_token_here'
)

# 发送消息
response = client.send_message(
    content='如何开通高级版？',
    conversation_id='conv001'
)

print(response['data']['content'])

# 获取订单列表
orders = client.get_orders(
    page=1,
    size=10,
    status='PAID'
)

print(orders['data']['records'])
```

### 11.3 cURL示例

```bash
# 登录
curl -X POST https://api.example.com/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"Admin@123456"}'

# 发送消息
curl -X POST https://api.example.com/api/chat/messages \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"content":"你好"}'

# 获取订单列表
curl -X GET "https://api.example.com/api/orders?page=1&size=10" \
  -H "Authorization: Bearer YOUR_TOKEN"
```

---

## 12. 接口限流

### 12.1 限流规则

| 接口类型 | 限流策略 | 说明 |
|----------|----------|------|
| 登录接口 | 5次/分钟/IP | 防止暴力破解 |
| AI对话接口 | 30次/分钟/用户 | 正常使用限制 |
| 文件上传接口 | 10次/分钟/用户 | 防止滥用 |
| 其他接口 | 60次/分钟/用户 | 一般限制 |

### 12.2 限流响应

```json
{
  "code": 429,
  "message": "请求过于频繁，请稍后重试",
  "data": {
    "retryAfter": 30
  }
}
```

---

## 13. 常见问题

### 13.1 认证相关

**Q: Token过期怎么办？**  
A: 使用refreshToken调用刷新接口获取新Token，或重新登录

**Q: 如何获取refreshToken？**  
A: 登录成功后，响应数据中包含refreshToken

**Q: Token可以被续期吗？**  
A: 不可以，Token有效期固定，需要定期刷新

### 13.2 接口调用

**Q: 接口返回401错误？**  
A: 检查Token是否正确，是否已过期

**Q: 接口返回403错误？**  
A: 当前用户没有该接口的访问权限，联系管理员授权

**Q: 接口返回429错误？**  
A: 请求过于频繁，等待retryAfter秒后重试

**Q: 如何批量上传文档？**  
A: 使用批量上传接口，Content-Type设为multipart/form-data

### 13.3 WebSocket

**Q: WebSocket连接断开怎么办？**  
A: 重新建立连接，重新发送未处理的消息

**Q: 心跳包超时怎么办？**  
A: 检查网络连接，确保每30秒发送一次心跳包

---

## 14. 附录

### 14.1 权限对照表

| 权限代码 | 说明 | 需要角色 |
|----------|------|----------|
| user:list | 查看用户列表 | ADMIN |
| user:create | 创建用户 | ADMIN |
| user:update | 更新用户 | ADMIN |
| user:delete | 删除用户 | ADMIN |
| kb:list | 查看文档列表 | ADMIN, AGENT |
| kb:create | 创建文档 | ADMIN, AGENT |
| kb:update | 更新文档 | ADMIN, AGENT |
| kb:delete | 删除文档 | ADMIN |
| order:list | 查看订单 | ADMIN, AGENT, USER |
| order:create | 创建订单 | ADMIN, AGENT |
| chat:send | 发送消息 | 所有登录用户 |

### 14.2 数据字典

**用户状态**:
- ACTIVE: 正常
- INACTIVE: 禁用
- LOCKED: 锁定

**文档状态**:
- DRAFT: 草稿
- PUBLISHED: 已发布
- ARCHIVED: 已归档

**订单状态**:
- PENDING: 待支付
- PAID: 已支付
- COMPLETED: 已完成
- CANCELLED: 已取消
- REFUNDED: 已退款

### 14.3 接口版本历史

| 版本 | 日期 | 说明 |
|------|------|------|
| v1.0 | 2026-01-01 | 初始版本 |
| v1.1 | 2026-02-15 | 新增订单管理接口 |
| v1.2 | 2026-03-20 | 新增数据统计接口 |
| v1.3 | 2026-04-10 | 新增批量上传文档接口 |
| v2.0 | 2026-04-25 | 当前版本 |

---

**文档结束**

> **版权声明**: 本文档版权归AI智能客服系统产品团队所有。  
> **更新日期**: 2026-04-25
