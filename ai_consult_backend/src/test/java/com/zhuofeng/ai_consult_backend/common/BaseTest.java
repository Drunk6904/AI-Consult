package com.zhuofeng.ai_consult_backend.common;

import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;

@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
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

    protected String getV1ApiEndpoint(String path) {
        return getEndpoint("/api/v1" + path);
    }

    protected String getAdminApiEndpoint(String path) {
        return getEndpoint("/api/v1/admin" + path);
    }
}
