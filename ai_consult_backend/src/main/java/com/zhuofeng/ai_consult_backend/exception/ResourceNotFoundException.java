package com.zhuofeng.ai_consult_backend.exception;

public class ResourceNotFoundException extends BusinessException {
    
    public ResourceNotFoundException(String resource) {
        super(404, resource + "不存在");
    }
    
    public ResourceNotFoundException(String resource, Long id) {
        super(404, resource + "不存在，ID: " + id);
    }
}
