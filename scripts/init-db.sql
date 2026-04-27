-- 用户表
CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100) UNIQUE,
    phone VARCHAR(20),
    avatar VARCHAR(255),
    status INTEGER DEFAULT 1,
    profile TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 角色表
CREATE TABLE IF NOT EXISTS roles (
    id BIGSERIAL PRIMARY KEY,
    role_name VARCHAR(50) NOT NULL,
    role_code VARCHAR(50) UNIQUE NOT NULL,
    description VARCHAR(255),
    status INTEGER DEFAULT 1,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 权限表
CREATE TABLE IF NOT EXISTS permissions (
    id BIGSERIAL PRIMARY KEY,
    permission_name VARCHAR(100) NOT NULL,
    permission_code VARCHAR(100) UNIQUE NOT NULL,
    resource_type VARCHAR(20),
    parent_id BIGINT DEFAULT 0,
    path VARCHAR(255),
    icon VARCHAR(50),
    sort_order INTEGER DEFAULT 0,
    status INTEGER DEFAULT 1,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 用户角色关联表
CREATE TABLE IF NOT EXISTS user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, role_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE
);

-- 角色权限关联表
CREATE TABLE IF NOT EXISTS role_permissions (
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (role_id, permission_id),
    FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE,
    FOREIGN KEY (permission_id) REFERENCES permissions(id) ON DELETE CASCADE
);

-- 向量数据表（RAG 知识库）
CREATE TABLE IF NOT EXISTS vector_embedding (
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

-- 创建向量索引（IVFFlat）
CREATE INDEX IF NOT EXISTS idx_vector_embedding 
ON vector_embedding 
USING ivfflat (embedding vector_cosine_ops) 
WITH (lists = 100);

-- 聊天会话表
CREATE TABLE IF NOT EXISTS chat_sessions (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT,
    session_key VARCHAR(64),
    title VARCHAR(255),
    dify_conversation_id VARCHAR(64),
    transfer_record_id BIGINT,
    session_mode VARCHAR(20),
    status INTEGER,
    message_count INTEGER,
    last_message_time TIMESTAMP,
    last_message_preview VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expired_at TIMESTAMP,
    
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

-- 聊天消息表
CREATE TABLE IF NOT EXISTS chat_messages (
    id BIGSERIAL PRIMARY KEY,
    session_id BIGINT NOT NULL,
    message_id VARCHAR(64),
    role VARCHAR(20) NOT NULL,
    message_type VARCHAR(20),
    content TEXT NOT NULL,
    sources TEXT,
    dify_message_id VARCHAR(64),
    is_read BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    confidence DOUBLE PRECISION,
    channel VARCHAR(20),
    
    FOREIGN KEY (session_id) REFERENCES chat_sessions(id) ON DELETE CASCADE
);

-- 知识库文档表
CREATE TABLE IF NOT EXISTS knowledge_documents (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    original_filename VARCHAR(255),
    file_path VARCHAR(500),
    file_size BIGINT,
    file_type VARCHAR(50),
    status VARCHAR(20) DEFAULT 'pending',
    word_count INTEGER,
    chunk_count INTEGER,
    metadata JSONB,
    created_by BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL
);

-- 系统配置表
CREATE TABLE IF NOT EXISTS system_config (
    id BIGSERIAL PRIMARY KEY,
    config_key VARCHAR(100) UNIQUE NOT NULL,
    config_value TEXT,
    description VARCHAR(255),
    config_type VARCHAR(50) DEFAULT 'string',
    is_sensitive BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 订单表
CREATE TABLE IF NOT EXISTS orders (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    order_no VARCHAR(50) UNIQUE NOT NULL,
    product_name VARCHAR(200) NOT NULL,
    product_type VARCHAR(50),
    amount DECIMAL(12, 2),
    status VARCHAR(20),
    order_date DATE,
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 服务记录表
CREATE TABLE IF NOT EXISTS service_records (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    session_id BIGINT,
    service_type VARCHAR(50),
    description TEXT,
    status VARCHAR(20),
    resolution TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (session_id) REFERENCES chat_sessions(id) ON DELETE SET NULL
);

-- 转接记录表（人工客服）- 必须在 customer_service_messages 之前创建
CREATE TABLE IF NOT EXISTS transfer_records (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    from_agent_id BIGINT,
    to_agent_id BIGINT,
    reason VARCHAR(500),
    status INTEGER NOT NULL DEFAULT 0,
    ai_history TEXT,
    session_status VARCHAR(20) DEFAULT 'waiting',
    last_message_at TIMESTAMP,
    timeout_minutes INTEGER DEFAULT 30,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (from_agent_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (to_agent_id) REFERENCES users(id) ON DELETE SET NULL
);

-- 客服状态表
CREATE TABLE IF NOT EXISTS agent_status (
    id BIGSERIAL PRIMARY KEY,
    agent_id BIGINT NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL,
    max_concurrent INTEGER,
    current_concurrent INTEGER,
    last_active_at TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    FOREIGN KEY (agent_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 人工客服消息表
CREATE TABLE IF NOT EXISTS customer_service_messages (
    id BIGSERIAL PRIMARY KEY,
    record_id BIGINT NOT NULL,
    sender_id BIGINT,
    receiver_id BIGINT,
    content VARCHAR(2000) NOT NULL,
    message_type VARCHAR(20) NOT NULL,
    sender_type VARCHAR(20) NOT NULL,
    is_read BOOLEAN DEFAULT FALSE,
    delivery_status VARCHAR(20) DEFAULT 'sent',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    FOREIGN KEY (record_id) REFERENCES transfer_records(id) ON DELETE CASCADE
);

-- 文档处理任务表
CREATE TABLE IF NOT EXISTS document_process_task (
    id BIGSERIAL PRIMARY KEY,
    task_id VARCHAR(64) UNIQUE NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    file_size BIGINT,
    file_type VARCHAR(50),
    status VARCHAR(20) NOT NULL DEFAULT 'pending',
    error_message TEXT,
    progress INTEGER DEFAULT 0,
    result_data TEXT,
    metadata TEXT,
    progress_message VARCHAR(500),
    target_knowledge_base_id VARCHAR(64),
    target_knowledge_base_name VARCHAR(255),
    dify_document_id VARCHAR(64),
    table_config TEXT,
    created_by BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL
);

-- 问题分类表（预定义分类）
CREATE TABLE IF NOT EXISTS question_categories (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    keywords TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 消息分类结果表（存储每条消息的分类结果）
CREATE TABLE IF NOT EXISTS message_classifications (
    id BIGSERIAL PRIMARY KEY,
    message_id BIGINT NOT NULL,
    category_level1 VARCHAR(100),
    category_level2 VARCHAR(100),
    full_category VARCHAR(200),
    confidence DOUBLE PRECISION,
    classification_method VARCHAR(20),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    FOREIGN KEY (message_id) REFERENCES chat_messages(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_message_classifications_message_id ON message_classifications(message_id);
CREATE INDEX IF NOT EXISTS idx_message_classifications_full_category ON message_classifications(full_category);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_users_username ON users(username);
CREATE INDEX IF NOT EXISTS idx_users_email ON users(email);
CREATE INDEX IF NOT EXISTS idx_chat_sessions_user_id ON chat_sessions(user_id);
CREATE INDEX IF NOT EXISTS idx_chat_messages_session_id ON chat_messages(session_id);
CREATE INDEX IF NOT EXISTS idx_knowledge_documents_status ON knowledge_documents(status);
CREATE INDEX IF NOT EXISTS idx_vector_embedding_tags ON vector_embedding USING GIN(tags);
CREATE INDEX IF NOT EXISTS idx_orders_user_id ON orders(user_id);
CREATE INDEX IF NOT EXISTS idx_service_records_user_id ON service_records(user_id);
CREATE INDEX IF NOT EXISTS idx_agent_status_agent_id ON agent_status(agent_id);
CREATE INDEX IF NOT EXISTS idx_customer_service_messages_record_id ON customer_service_messages(record_id);
CREATE INDEX IF NOT EXISTS idx_transfer_records_user_id ON transfer_records(user_id);
CREATE INDEX IF NOT EXISTS idx_document_process_task_task_id ON document_process_task(task_id);

-- 插入基础数据

-- 默认角色
INSERT INTO roles (role_name, role_code, description, status) VALUES
('超级管理员', 'ADMIN', '系统超级管理员，拥有所有权限', 1),
('普通用户', 'USER', '普通用户，拥有基本使用权限', 1),
('访客', 'GUEST', '访客，仅拥有查看权限', 1),
('客服', 'AGENT', '客服人员，处理人工客服请求', 1)
ON CONFLICT (role_code) DO NOTHING;

-- 默认权限
INSERT INTO permissions (permission_name, permission_code, resource_type, description, parent_id, path, icon, sort_order, status) VALUES
('查看知识库', 'knowledge:view', 'MENU', '查看知识库列表和详情', 0, '/knowledge', 'document', 1, 1),
('上传文档', 'knowledge:upload', 'BUTTON', '上传文档到知识库', 0, NULL, NULL, 2, 1),
('删除文档', 'knowledge:delete', 'BUTTON', '从知识库删除文档', 0, NULL, NULL, 3, 1),
('编辑文档', 'knowledge:edit', 'BUTTON', '编辑知识库文档', 0, NULL, NULL, 4, 1),
('查看用户', 'user:view', 'MENU', '查看用户列表', 0, '/users', 'user', 5, 1),
('编辑用户', 'user:edit', 'BUTTON', '编辑用户信息', 0, NULL, NULL, 6, 1),
('删除用户', 'user:delete', 'BUTTON', '删除用户', 0, NULL, NULL, 7, 1),
('查看角色', 'role:view', 'MENU', '查看角色列表', 0, '/roles', 'role', 8, 1),
('编辑角色', 'role:edit', 'BUTTON', '编辑角色权限', 0, NULL, NULL, 9, 1),
('删除角色', 'role:delete', 'BUTTON', '删除角色', 0, NULL, NULL, 10, 1),
('查看配置', 'settings:view', 'MENU', '查看系统配置', 0, '/settings', 'setting', 11, 1),
('编辑配置', 'settings:edit', 'BUTTON', '编辑系统配置', 0, NULL, NULL, 12, 1),
('客服工作台', 'agent:workspace', 'MENU', '客服工作台', 0, '/agent', 'customer-service', 13, 1),
('数据分析', 'analytics:view', 'MENU', '数据分析', 0, '/analytics', 'chart', 14, 1)
ON CONFLICT (permission_code) DO NOTHING;

-- 默认管理员账户（密码：admin123）
INSERT INTO users (username, password, email, status) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iDJ3LX6N.zmdr9k7uOCQb376NoUnu', 'admin@example.com', 1),
('testuser', '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'test@example.com', 1)
ON CONFLICT (username) DO NOTHING;

-- 给管理员分配 ADMIN 角色
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r 
WHERE u.username = 'admin' AND r.role_code = 'ADMIN'
ON CONFLICT (user_id, role_id) DO NOTHING;

-- 给测试用户分配 USER 角色
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r 
WHERE u.username = 'testuser' AND r.role_code = 'USER'
ON CONFLICT (user_id, role_id) DO NOTHING;

-- 给 ADMIN 角色分配所有权限
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p 
WHERE r.role_code = 'ADMIN'
ON CONFLICT (role_id, permission_id) DO NOTHING;

-- 给 USER 角色分配基本权限
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p 
WHERE r.role_code = 'USER' AND p.permission_code IN ('knowledge:view', 'analytics:view')
ON CONFLICT (role_id, permission_id) DO NOTHING;

-- 给 AGENT 角色分配客服相关权限
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p 
WHERE r.role_code = 'AGENT' AND p.permission_code IN ('agent:workspace', 'knowledge:view')
ON CONFLICT (role_id, permission_id) DO NOTHING;
