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

    // Salvăm o alertă nouă în baza de date
    public void logAttack(String type, String ip, String payload, String endpoint, String severity) {
        SecurityLog log = new SecurityLog(type, ip, payload, endpoint, severity);
        securityLogRepository.save(log);
    }

    // Aducem toate alertele, ordonate descrescător (cele mai noi primele)
    public List<SecurityLog> getAllLogs() {
        return securityLogRepository.findAll(Sort.by(Sort.Direction.DESC, "timestamp"));
    }
}