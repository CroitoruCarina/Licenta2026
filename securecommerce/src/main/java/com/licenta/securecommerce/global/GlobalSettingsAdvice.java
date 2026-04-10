package com.licenta.securecommerce.global;

import com.licenta.securecommerce.model.StoreSettings;
import com.licenta.securecommerce.repository.StoreSettingsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalSettingsAdvice {

    @Autowired
    private StoreSettingsRepository storeSettingsRepository;

    // Această metodă rulează automat înainte de ORICE pagină
    // și trimite setările sub numele de "globalSettings" către HTML
    @ModelAttribute("globalSettings")
    public StoreSettings getGlobalSettings() {
        return storeSettingsRepository.findById(1).orElse(new StoreSettings());
    }
}
