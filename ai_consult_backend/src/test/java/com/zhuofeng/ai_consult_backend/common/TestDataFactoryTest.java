package com.zhuofeng.ai_consult_backend.common;

import com.zhuofeng.ai_consult_backend.model.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class TestDataFactoryTest {

    @Test
    void testCreateUser() {
        User user = TestDataFactory.createUser();
        
        assertNotNull(user);
        assertNotNull(user.getUsername());
        assertNotNull(user.getEmail());
        assertNotNull(user.getPassword());
        assertEquals(1, user.getStatus());
        assertNotNull(user.getCreatedAt());
        assertNotNull(user.getUpdatedAt());
    }

    @Test
    void testCreateUserWithCustomUsername() {
        User user = TestDataFactory.createUser("customuser", "custom@example.com");
        
        assertEquals("customuser", user.getUsername());
        assertEquals("custom@example.com", user.getEmail());
    }

    @Test
    void testCreateAdminUser() {
        User admin = TestDataFactory.createAdminUser();
        
        assertNotNull(admin);
        assertEquals("admin", admin.getUsername());
        assertFalse(admin.getRoles().isEmpty());
        assertTrue(admin.getRoles().stream()
                .anyMatch(role -> "ADMIN".equals(role.getRoleCode())));
    }

    @Test
    void testCreateChatSession() {
        var session = TestDataFactory.createChatSession();
        
        assertNotNull(session);
        assertNotNull(session.getSessionKey());
        assertEquals("ai", session.getSessionMode());
        assertEquals(1, session.getStatus());
    }

    @Test
    void testCreateChatMessage() {
        var session = TestDataFactory.createChatSession();
        var message = TestDataFactory.createUserMessage(session, "你好，我有问题");
        
        assertNotNull(message);
        assertEquals("user", message.getRole());
        assertEquals("你好，我有问题", message.getContent());
        assertEquals("normal", message.getMessageType());
        assertFalse(message.getIsRead());
    }

    @Test
    void testPasswordEncoding() {
        String rawPassword = "password123";
        String encoded = TestUtils.encodePassword(rawPassword);
        
        assertNotNull(encoded);
        assertNotEquals(rawPassword, encoded);
        assertTrue(TestUtils.matchesPassword(rawPassword, encoded));
        assertFalse(TestUtils.matchesPassword("wrongpassword", encoded));
    }

    @Test
    void testJsonConversion() throws Exception {
        User user = TestDataFactory.createUser();
        user.setCreatedAt(null);
        user.setUpdatedAt(null);
        
        String json = TestUtils.asJsonString(user);
        
        assertNotNull(json);
        assertTrue(json.contains("testuser"));
        assertTrue(json.contains("test@example.com"));
    }

    @Test
    void testUniqueStringGeneration() {
        String unique1 = TestUtils.generateUniqueString("prefix");
        String unique2 = TestUtils.generateUniqueString("prefix");
        
        assertNotNull(unique1);
        assertNotNull(unique2);
        assertNotEquals(unique1, unique2);
        assertTrue(unique1.startsWith("prefix_"));
        assertTrue(unique2.startsWith("prefix_"));
    }

    @Test
    void testRandomEmailGeneration() {
        String email1 = TestUtils.generateRandomEmail();
        TestUtils.sleep(10);
        String email2 = TestUtils.generateRandomEmail();
        
        assertNotNull(email1);
        assertNotNull(email2);
        assertNotEquals(email1, email2);
        assertTrue(email1.endsWith("@example.com"));
        assertTrue(email2.endsWith("@example.com"));
    }
}
