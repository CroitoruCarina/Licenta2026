package com.licenta.securecommerce.service;

import com.licenta.securecommerce.model.BlackListedIP;
import com.licenta.securecommerce.repository.BlackListedIPRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginAttemptService {

    public static final int MAX_ATTEMPT = 5;
    private ConcurrentHashMap<String, Integer> attemptsCache = new ConcurrentHashMap<>();

    @Autowired
    private SecurityLogService securityLogService;

    @Autowired
    private BlackListedIPRepository blacklistedIPRepository;

    public void loginSucceeded(String key) {
        attemptsCache.remove(key);
    }

    public void loginFailed(String key) {
        int attempts = attemptsCache.getOrDefault(key, 0);
        attempts++;
        attemptsCache.put(key, attempts);

        securityLogService.logAttack("Autentificare Eșuată", key, "Parolă greșită (Încercarea " + attempts + ")", "/login", "LOW");

        if (attempts >= MAX_ATTEMPT) {

            securityLogService.logAttack("BRUTE FORCE DETECTED", key, "Multiple încercări eșuate (Credential Stuffing)", "/login", "CRITICAL");

            if (!blacklistedIPRepository.existsByIpAddress(key)) {
                BlackListedIP ban = new BlackListedIP();
                ban.setIpAddress(key);
                ban.setReason("Auto-Ban IPS: Atac Brute Force");
                blacklistedIPRepository.save(ban);
            }
        }
    }
}