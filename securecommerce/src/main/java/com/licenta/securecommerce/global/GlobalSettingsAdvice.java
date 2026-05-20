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

    @ModelAttribute("globalSettings")
    public StoreSettings getGlobalSettings() {
        return storeSettingsRepository.findById(1).orElse(new StoreSettings());
    }
}
