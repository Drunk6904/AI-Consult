package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.model.ServiceRecord;
import com.zhuofeng.ai_consult_backend.repository.ServiceRecordRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Slf4j
@Service
public class ServiceRecordService {

    @Autowired
    private ServiceRecordRepository serviceRecordRepository;

    public List<ServiceRecord> getAllServiceRecords() {
        return serviceRecordRepository.findAll();
    }

    public List<ServiceRecord> getServiceRecordsByUserId(Long userId) {
        return serviceRecordRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public ServiceRecord getServiceRecordById(Long id) {
        return serviceRecordRepository.findById(id).orElse(null);
    }

    @Transactional
    public ServiceRecord createServiceRecord(ServiceRecord record) {
        return serviceRecordRepository.save(record);
    }

    @Transactional
    public ServiceRecord updateServiceRecord(Long id, ServiceRecord recordDetails) {
        ServiceRecord record = serviceRecordRepository.findById(id).orElseThrow();
        record.setServiceType(recordDetails.getServiceType());
        record.setDescription(recordDetails.getDescription());
        record.setStatus(recordDetails.getStatus());
        record.setResolution(recordDetails.getResolution());
        return serviceRecordRepository.save(record);
    }

    @Transactional
    public void deleteServiceRecord(Long id) {
        serviceRecordRepository.deleteById(id);
    }

    @Transactional
    public ServiceRecord createFromChatSession(Long userId, Long sessionId, String description, String status) {
        ServiceRecord record = new ServiceRecord();
        record.setUserId(userId);
        record.setSessionId(sessionId);
        record.setServiceType("ai_consultation");
        record.setDescription(description);
        record.setStatus(status);
        return serviceRecordRepository.save(record);
    }
}
