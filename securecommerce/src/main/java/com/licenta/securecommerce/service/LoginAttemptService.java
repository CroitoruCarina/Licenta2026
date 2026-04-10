package com.licenta.securecommerce.service;

import com.licenta.securecommerce.model.BlackListedIP;
import com.licenta.securecommerce.repository.BlackListedIPRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginAttemptService {

    public static final int MAX_ATTEMPT = 5;
    // Memorie temporară pentru a număra încercările per IP
    private ConcurrentHashMap<String, Integer> attemptsCache = new ConcurrentHashMap<>();

    @Autowired
    private SecurityLogService securityLogService;

    @Autowired
    private BlackListedIPRepository blacklistedIPRepository;

    // Metodă apelată când utilizatorul reușește să se logheze (resetăm contorul)
    public void loginSucceeded(String key) {
        attemptsCache.remove(key);
    }

    // Metodă apelată când utilizatorul greșește parola
    public void loginFailed(String key) {
        int attempts = attemptsCache.getOrDefault(key, 0);
        attempts++;
        attemptsCache.put(key, attempts);

        // Scriem în jurnal fiecare încercare eșuată
        securityLogService.logAttack("Autentificare Eșuată", key, "Parolă greșită (Încercarea " + attempts + ")", "/login", "LOW");

        // Dacă a depășit limita, BĂTĂM CU CIOCANUL!
        if (attempts >= MAX_ATTEMPT) {

            securityLogService.logAttack("BRUTE FORCE DETECTED", key, "Multiple încercări eșuate (Credential Stuffing)", "/login", "CRITICAL");

            // Salvăm IP-ul în baza de date la lista neagră
            if (!blacklistedIPRepository.existsByIpAddress(key)) {
                BlackListedIP ban = new BlackListedIP();
                ban.setIpAddress(key);
                ban.setReason("Auto-Ban IPS: Atac Brute Force");
                blacklistedIPRepository.save(ban);
            }
        }
    }
}