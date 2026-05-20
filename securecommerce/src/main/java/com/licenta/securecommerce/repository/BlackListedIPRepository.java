package com.licenta.securecommerce.repository;

import com.licenta.securecommerce.model.BlackListedIP;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BlackListedIPRepository extends JpaRepository<BlackListedIP, Long> {
    boolean existsByIpAddress(String ipAddress);
}