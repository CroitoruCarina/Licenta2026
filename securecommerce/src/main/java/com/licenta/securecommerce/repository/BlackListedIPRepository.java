package com.licenta.securecommerce.repository;

import com.licenta.securecommerce.model.BlackListedIP;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BlackListedIPRepository extends JpaRepository<BlackListedIP, Long> { //JpaRepsoitory ofera metode crud pt entitatea blacklistedip
    boolean existsByIpAddress(String ipAddress);
}