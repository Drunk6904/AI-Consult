package com.zhuofeng.ai_consult_backend.common;

public abstract class BaseTest {

    protected abstract void init();

    protected String getEndpoint(String path) {
        if (!path.startsWith("/")) {
            path = "/" + path;
        }
        return path;
    }

    protected String getApiEndpoint(String path) {
        return getEndpoint("/api" + path);
    }
}
