package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.model.CustomerServiceMessage;
import com.zhuofeng.ai_consult_backend.model.TransferRecord;
import com.zhuofeng.ai_consult_backend.repository.CustomerServiceMessageRepository;
import com.zhuofeng.ai_consult_backend.repository.TransferRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CustomerServiceMessageService 单元测试")
class CustomerServiceMessageServiceTest {

    @Mock
    private CustomerServiceMessageRepository messageRepository;

    @Mock
    private TransferRecordRepository transferRecordRepository;

    @InjectMocks
    private CustomerServiceMessageService messageService;

    private CustomerServiceMessage testMessage;
    private TransferRecord testRecord;

    @BeforeEach
    void setUp() {
        testRecord = new TransferRecord();
        testRecord.setId(1L);
        testRecord.setUserId(100L);
        testRecord.setToAgentId(200L);
        testRecord.setStatus(1);
        testRecord.setReason("测试请求");
        testRecord.setCreatedAt(LocalDateTime.now());
        testRecord.setUpdatedAt(LocalDateTime.now());

        testMessage = new CustomerServiceMessage();
        testMessage.setId(1L);
        testMessage.setRecordId(1L);
        testMessage.setSenderId(100L);
        testMessage.setReceiverId(200L);
        testMessage.setContent("测试消息内容");
        testMessage.setSenderType("user");
        testMessage.setMessageType("text");
        testMessage.setIsRead(false);
        testMessage.setCreatedAt(LocalDateTime.now());
    }

    @Test
    @DisplayName("测试保存消息 - 成功")
    void testSaveMessage_Success() {
        CustomerServiceMessage savedMessage = new CustomerServiceMessage();
        savedMessage.setId(1L);
        savedMessage.setRecordId(1L);
        savedMessage.setSenderId(100L);
        savedMessage.setReceiverId(200L);
        savedMessage.setContent("测试消息");
        savedMessage.setSenderType("user");
        savedMessage.setMessageType("text");
        savedMessage.setIsRead(false);
        savedMessage.setCreatedAt(LocalDateTime.now());

        when(messageRepository.save(any(CustomerServiceMessage.class))).thenReturn(savedMessage);

        CustomerServiceMessage result = messageService.saveMessage(
                1L, 100L, 200L, "测试消息", "user", "text");

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("测试消息", result.getContent());
        assertEquals("user", result.getSenderType());
        assertEquals("text", result.getMessageType());
        assertFalse(result.getIsRead());

        verify(messageRepository, times(1)).save(any(CustomerServiceMessage.class));
    }

    @Test
    @DisplayName("测试保存消息 - 系统消息")
    void testSaveMessage_SystemMessage() {
        testMessage.setSenderId(null);
        testMessage.setSenderType("system");
        testMessage.setMessageType("system_notice");

        when(messageRepository.save(any(CustomerServiceMessage.class))).thenReturn(testMessage);

        CustomerServiceMessage result = messageService.saveMessage(
                1L, null, null, "系统通知", "system", "system_notice");

        assertNotNull(result);
        assertEquals("system", result.getSenderType());
        assertEquals("system_notice", result.getMessageType());
        assertNull(result.getSenderId());

        verify(messageRepository, times(1)).save(any(CustomerServiceMessage.class));
    }

    @Test
    @DisplayName("测试根据记录 ID 获取消息 - 有数据")
    void testGetMessagesByRecordId_WithData() {
        List<CustomerServiceMessage> messages = Arrays.asList(
                createMessage(1L, "消息 1"),
                createMessage(2L, "消息 2"),
                createMessage(3L, "消息 3")
        );

        when(messageRepository.findByRecordIdOrderByCreatedAtAsc(1L)).thenReturn(messages);

        List<CustomerServiceMessage> result = messageService.getMessagesByRecordId(1L);

        assertNotNull(result);
        assertEquals(3, result.size());
        assertEquals("消息 1", result.get(0).getContent());
        assertEquals("消息 2", result.get(1).getContent());
        assertEquals("消息 3", result.get(2).getContent());

        verify(messageRepository, times(1)).findByRecordIdOrderByCreatedAtAsc(1L);
    }

    @Test
    @DisplayName("测试根据记录 ID 获取消息 - 空数据")
    void testGetMessagesByRecordId_Empty() {
        when(messageRepository.findByRecordIdOrderByCreatedAtAsc(1L)).thenReturn(Arrays.asList());

        List<CustomerServiceMessage> result = messageService.getMessagesByRecordId(1L);

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(messageRepository, times(1)).findByRecordIdOrderByCreatedAtAsc(1L);
    }

    @Test
    @DisplayName("测试获取未读消息 - 有数据")
    void testGetUnreadMessages_WithData() {
        List<CustomerServiceMessage> unreadMessages = Arrays.asList(
                createMessage(1L, "未读消息 1"),
                createMessage(2L, "未读消息 2")
        );
        unreadMessages.forEach(m -> m.setIsRead(false));

        when(messageRepository.findByReceiverIdAndIsReadFalse(200L)).thenReturn(unreadMessages);

        List<CustomerServiceMessage> result = messageService.getUnreadMessages(200L);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertFalse(result.get(0).getIsRead());
        assertFalse(result.get(1).getIsRead());

        verify(messageRepository, times(1)).findByReceiverIdAndIsReadFalse(200L);
    }

    @Test
    @DisplayName("测试获取未读消息 - 无未读消息")
    void testGetUnreadMessages_None() {
        when(messageRepository.findByReceiverIdAndIsReadFalse(200L)).thenReturn(Arrays.asList());

        List<CustomerServiceMessage> result = messageService.getUnreadMessages(200L);

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(messageRepository, times(1)).findByReceiverIdAndIsReadFalse(200L);
    }

    @Test
    @DisplayName("测试获取未读消息数量")
    void testGetUnreadCount() {
        when(messageRepository.countByRecordIdAndReceiverIdAndIsReadFalse(1L, 200L)).thenReturn(5L);

        Long result = messageService.getUnreadCount(1L, 200L);

        assertEquals(5L, result);
        verify(messageRepository, times(1)).countByRecordIdAndReceiverIdAndIsReadFalse(1L, 200L);
    }

    @Test
    @DisplayName("测试获取未读消息数量 - 零")
    void testGetUnreadCount_Zero() {
        when(messageRepository.countByRecordIdAndReceiverIdAndIsReadFalse(1L, 200L)).thenReturn(0L);

        Long result = messageService.getUnreadCount(1L, 200L);

        assertEquals(0L, result);
        verify(messageRepository, times(1)).countByRecordIdAndReceiverIdAndIsReadFalse(1L, 200L);
    }

    @Test
    @DisplayName("测试标记消息为已读 - 成功")
    void testMarkAsRead_Success() {
        CustomerServiceMessage message = createMessage(1L, "测试消息");
        message.setIsRead(false);

        when(messageRepository.findById(1L)).thenReturn(Optional.of(message));
        when(messageRepository.save(any(CustomerServiceMessage.class))).thenReturn(message);

        messageService.markAsRead(1L);

        verify(messageRepository, times(1)).findById(1L);
        verify(messageRepository, times(1)).save(any(CustomerServiceMessage.class));
        assertTrue(message.getIsRead());
    }

    @Test
    @DisplayName("测试标记消息为已读 - 消息不存在")
    void testMarkAsRead_NotFound() {
        when(messageRepository.findById(1L)).thenReturn(Optional.empty());

        messageService.markAsRead(1L);

        verify(messageRepository, times(1)).findById(1L);
        verify(messageRepository, never()).save(any(CustomerServiceMessage.class));
    }

    @Test
    @DisplayName("测试标记消息为已读 - 消息已经是已读")
    void testMarkAsRead_AlreadyRead() {
        CustomerServiceMessage message = createMessage(1L, "测试消息");
        message.setIsRead(true);

        when(messageRepository.findById(1L)).thenReturn(Optional.of(message));
        when(messageRepository.save(any(CustomerServiceMessage.class))).thenReturn(message);

        messageService.markAsRead(1L);

        verify(messageRepository, times(1)).findById(1L);
        verify(messageRepository, times(1)).save(any(CustomerServiceMessage.class));
        assertTrue(message.getIsRead());
    }

    @Test
    @DisplayName("测试标记所有消息为已读 - 成功")
    void testMarkAllAsRead_Success() {
        List<CustomerServiceMessage> messages = Arrays.asList(
                createMessageForUser(1L, "消息 1", 200L, false),
                createMessageForUser(2L, "消息 2", 200L, false),
                createMessageForUser(3L, "消息 3", 200L, true)
        );

        when(messageRepository.findByRecordIdOrderByCreatedAtAsc(1L)).thenReturn(messages);

        messageService.markAllAsRead(1L, 200L);

        verify(messageRepository, times(1)).findByRecordIdOrderByCreatedAtAsc(1L);
        verify(messageRepository, times(2)).save(any(CustomerServiceMessage.class));

        assertTrue(messages.get(0).getIsRead());
        assertTrue(messages.get(1).getIsRead());
        assertTrue(messages.get(2).getIsRead());
    }

    @Test
    @DisplayName("测试标记所有消息为已读 - 没有消息")
    void testMarkAllAsRead_Empty() {
        when(messageRepository.findByRecordIdOrderByCreatedAtAsc(1L)).thenReturn(Arrays.asList());

        messageService.markAllAsRead(1L, 200L);

        verify(messageRepository, times(1)).findByRecordIdOrderByCreatedAtAsc(1L);
        verify(messageRepository, never()).save(any(CustomerServiceMessage.class));
    }

    @Test
    @DisplayName("测试标记所有消息为已读 - 只标记未读消息")
    void testMarkAllAsRead_OnlyUnread() {
        List<CustomerServiceMessage> messages = Arrays.asList(
                createMessageForUser(1L, "消息 1", 200L, false),
                createMessageForUser(2L, "消息 2", 300L, false),
                createMessageForUser(3L, "消息 3", 200L, true)
        );

        when(messageRepository.findByRecordIdOrderByCreatedAtAsc(1L)).thenReturn(messages);

        messageService.markAllAsRead(1L, 200L);

        verify(messageRepository, times(1)).findByRecordIdOrderByCreatedAtAsc(1L);
        verify(messageRepository, times(1)).save(any(CustomerServiceMessage.class));

        assertTrue(messages.get(0).getIsRead());
        assertFalse(messages.get(1).getIsRead());
        assertTrue(messages.get(2).getIsRead());
    }

    @Test
    @DisplayName("测试获取转接记录 - 存在")
    void testGetTransferRecord_Exists() {
        when(transferRecordRepository.findById(1L)).thenReturn(Optional.of(testRecord));

        Optional<TransferRecord> result = messageService.getTransferRecord(1L);

        assertTrue(result.isPresent());
        assertEquals(1L, result.get().getId());
        assertEquals(100L, result.get().getUserId());
        assertEquals(200L, result.get().getToAgentId());

        verify(transferRecordRepository, times(1)).findById(1L);
    }

    @Test
    @DisplayName("测试获取转接记录 - 不存在")
    void testGetTransferRecord_NotExists() {
        when(transferRecordRepository.findById(1L)).thenReturn(Optional.empty());

        Optional<TransferRecord> result = messageService.getTransferRecord(1L);

        assertFalse(result.isPresent());
        verify(transferRecordRepository, times(1)).findById(1L);
    }

    private CustomerServiceMessage createMessage(Long id, String content) {
        CustomerServiceMessage message = new CustomerServiceMessage();
        message.setId(id);
        message.setRecordId(1L);
        message.setSenderId(100L);
        message.setReceiverId(200L);
        message.setContent(content);
        message.setSenderType("user");
        message.setMessageType("text");
        message.setIsRead(false);
        message.setCreatedAt(LocalDateTime.now());
        return message;
    }

    private CustomerServiceMessage createMessageForUser(Long id, String content, Long receiverId, boolean isRead) {
        CustomerServiceMessage message = new CustomerServiceMessage();
        message.setId(id);
        message.setRecordId(1L);
        message.setSenderId(100L);
        message.setReceiverId(receiverId);
        message.setContent(content);
        message.setSenderType("user");
        message.setMessageType("text");
        message.setIsRead(isRead);
        message.setCreatedAt(LocalDateTime.now());
        return message;
    }
}
