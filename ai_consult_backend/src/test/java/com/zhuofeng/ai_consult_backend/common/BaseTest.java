package com.zhuofeng.ai_consult_backend.common;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ExtendWith(MockitoExtension.class)
public abstract class BaseTest {

    @Resource
    protected MockMvc mockMvc;

    @Resource
    protected WebApplicationContext webApplicationContext;

    @BeforeEach
    public void setUp() {
        init();
    }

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
