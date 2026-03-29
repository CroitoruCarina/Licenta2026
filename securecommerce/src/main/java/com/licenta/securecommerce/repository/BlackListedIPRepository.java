package com.licenta.securecommerce.repository;

import com.licenta.securecommerce.model.BlackListedIP;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BlackListedIPRepository extends JpaRepository<BlackListedIP, Long> {
    // Funcție magică Spring care verifică automat dacă un IP există deja în listă
    boolean existsByIpAddress(String ipAddress);
}