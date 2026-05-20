package com.licenta.securecommerce.service;

import com.licenta.securecommerce.model.SecurityLog;
import com.licenta.securecommerce.repository.SecurityLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SecurityLogService {

    @Autowired
    SecurityLogRepository securityLogRepository;

    public void logAttack(String type, String ip, String payload, String endpoint, String severity) {
        SecurityLog log = new SecurityLog(type, ip, payload, endpoint, severity);
        securityLogRepository.save(log);
    }

    public List<SecurityLog> getAllLogs() {
        return securityLogRepository.findAll(Sort.by(Sort.Direction.DESC, "timestamp"));
    }
}