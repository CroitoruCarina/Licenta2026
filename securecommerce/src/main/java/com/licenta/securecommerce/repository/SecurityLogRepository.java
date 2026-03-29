package com.licenta.securecommerce.repository;

import com.licenta.securecommerce.model.SecurityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SecurityLogRepository extends JpaRepository<SecurityLog, Long> {
    // Aici putem adăuga ulterior metode de filtrare (ex: găsește toate atacurile XSS)
}