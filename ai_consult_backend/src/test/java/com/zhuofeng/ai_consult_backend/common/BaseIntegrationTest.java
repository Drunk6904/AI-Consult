package com.zhuofeng.ai_consult_backend.common;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class BaseIntegrationTest extends BaseTest {

    @Autowired
    protected MockMvc mockMvc;

    @BeforeEach
    public void setUp() throws java.lang.Exception {
        init();
    }

    @Override
    public void init() {
        integrationInit();
    }

    protected void integrationInit() {
    }

    protected void cleanup() {
    }
}
