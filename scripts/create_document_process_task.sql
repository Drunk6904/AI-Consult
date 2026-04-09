-- 文档处理任务表
CREATE TABLE IF NOT EXISTS document_process_task (
    id BIGSERIAL PRIMARY KEY,
    task_id VARCHAR(64) UNIQUE NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    file_size BIGINT,
    file_type VARCHAR(50),
    status VARCHAR(20) DEFAULT 'pending',
    error_message TEXT,
    progress INTEGER DEFAULT 0,
    result_data TEXT,
    metadata JSONB,
    created_by BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_document_process_task_task_id ON document_process_task(task_id);
CREATE INDEX IF NOT EXISTS idx_document_process_task_status ON document_process_task(status);
CREATE INDEX IF NOT EXISTS idx_document_process_task_created_by ON document_process_task(created_by);
