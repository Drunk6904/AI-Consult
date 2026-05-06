-- 修改 metadata 字段从 JSONB 到 TEXT 类型
ALTER TABLE document_process_task ALTER COLUMN metadata TYPE TEXT;
