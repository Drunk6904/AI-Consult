package com.zhuofeng.ai_consult_backend.common;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public abstract class BaseUnitTest {

    @BeforeEach
    public void setUp() {
        init();
    }

    protected abstract void init();

    protected void cleanup() {
    }
}
