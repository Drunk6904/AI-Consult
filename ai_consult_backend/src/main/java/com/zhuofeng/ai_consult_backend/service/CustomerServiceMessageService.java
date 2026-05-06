package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.model.CustomerServiceMessage;
import com.zhuofeng.ai_consult_backend.model.TransferRecord;
import com.zhuofeng.ai_consult_backend.repository.CustomerServiceMessageRepository;
import com.zhuofeng.ai_consult_backend.repository.TransferRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class CustomerServiceMessageService {
    
    @Autowired
    private CustomerServiceMessageRepository messageRepository;
    
    @Autowired
    private TransferRecordRepository transferRecordRepository;
    
    @Transactional
    public CustomerServiceMessage saveMessage(Long recordId, Long senderId, Long receiverId, 
                                               String content, String senderType, String messageType) {
        CustomerServiceMessage message = new CustomerServiceMessage();
        message.setRecordId(recordId);
        message.setSenderId(senderId);
        message.setReceiverId(receiverId);
        message.setContent(content);
        message.setSenderType(senderType);
        message.setMessageType(messageType);
        message.setIsRead(false);
        
        return messageRepository.save(message);
    }
    
    public List<CustomerServiceMessage> getMessagesByRecordId(Long recordId) {
        return messageRepository.findByRecordIdOrderByCreatedAtAsc(recordId);
    }
    
    public List<CustomerServiceMessage> getMessagesByUserId(Long userId) {
        List<TransferRecord> records = transferRecordRepository.findByUserId(userId);
        if (records.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> recordIds = records.stream()
                .map(TransferRecord::getId)
                .collect(Collectors.toList());
        return messageRepository.findByRecordIdInOrderByCreatedAtAsc(recordIds);
    }
    
    public List<TransferRecord> getTransferRecordsByUserId(Long userId) {
        return transferRecordRepository.findByUserId(userId);
    }
    
    public List<CustomerServiceMessage> getUnreadMessages(Long receiverId) {
        return messageRepository.findByReceiverIdAndIsReadFalse(receiverId);
    }
    
    public Long getUnreadCount(Long recordId, Long receiverId) {
        return messageRepository.countByRecordIdAndReceiverIdAndIsReadFalse(recordId, receiverId);
    }
    
    @Transactional
    public void markAsRead(Long messageId) {
        Optional<CustomerServiceMessage> messageOpt = messageRepository.findById(messageId);
        messageOpt.ifPresent(message -> {
            message.setIsRead(true);
            messageRepository.save(message);
        });
    }
    
    @Transactional
    public void markAllAsRead(Long recordId, Long receiverId) {
        List<CustomerServiceMessage> unreadMessages = messageRepository.findByRecordIdOrderByCreatedAtAsc(recordId);
        unreadMessages.stream()
            .filter(m -> receiverId != null && m.getReceiverId() != null && m.getReceiverId().equals(receiverId) && !m.getIsRead())
            .forEach(m -> {
                m.setIsRead(true);
                messageRepository.save(m);
            });
    }
    
    public Optional<TransferRecord> getTransferRecord(Long recordId) {
        return transferRecordRepository.findById(recordId);
    }
}
