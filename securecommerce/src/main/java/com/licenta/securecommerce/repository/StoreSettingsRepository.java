package com.licenta.securecommerce.repository;

import com.licenta.securecommerce.model.StoreSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoreSettingsRepository extends JpaRepository<StoreSettings, Integer> {
}