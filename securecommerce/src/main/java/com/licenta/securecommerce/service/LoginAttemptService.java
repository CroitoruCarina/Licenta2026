package com.licenta.securecommerce.service;

import com.licenta.securecommerce.model.BlackListedIP;
import com.licenta.securecommerce.model.StoreSettings;
import com.licenta.securecommerce.repository.BlackListedIPRepository;
import com.licenta.securecommerce.repository.StoreSettingsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;

@Service //face din LoginAttemptService un bean - poate fi injectata cu @AutoWired in listenere
public class LoginAttemptService {

    private ConcurrentHashMap<String, Integer> attemptsCache = new ConcurrentHashMap<>(); //contorul de incercari per IP

    @Autowired //bean injectat
    private SecurityLogService securityLogService; //serviciul de jurnalizare

    @Autowired
    private BlackListedIPRepository blacklistedIPRepository; //repository-ul de IP-uri blocate

    @Autowired
    private StoreSettingsRepository storeSettingsRepository; //repository-ul de setari ale magazinului

    private int getMaxAttempts() { //metoda care intoarce cate incercari gresite sunt permise inainte de blocare
        StoreSettings settings = storeSettingsRepository.findById(1).orElse(new StoreSettings());
        return settings.getIpsTriggerLimit() != null ? settings.getIpsTriggerLimit() : 5;
    }

    public void loginSucceeded(String key) { //se sterge contorul pt ip
        attemptsCache.remove(key);
    }

    public void loginFailed(String key) {
        int attempts = attemptsCache.getOrDefault(key, 0);
        attempts++;
        attemptsCache.put(key, attempts);

        securityLogService.logAttack("Autentificare Eșuată", key, "Parolă greșită (Încercarea " + attempts + ")", "/login", "LOW");

        if (attempts >= getMaxAttempts()) {
            securityLogService.logAttack("BRUTE FORCE DETECTED", key, "Multiple încercări eșuate ", "/login", "CRITICAL");

            if (!blacklistedIPRepository.existsByIpAddress(key)) { //daca ip-ul nu e deja blocat...
                BlackListedIP ban = new BlackListedIP(); //se creaza un obiect nou
                ban.setIpAddress(key);
                ban.setReason("Auto-Ban IPS: Atac Brute Force");
                blacklistedIPRepository.save(ban);
            }
        }
    }
}