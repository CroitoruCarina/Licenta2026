package com.licenta.securecommerce.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Column;

@Entity
public class StoreSettings {

    @Id
    private Integer id = 1; // Mereu 1, pentru că avem un singur rând de setări

    // --- SETĂRI AI & PERSONALIZARE ---
    private Double personalizationFee = 15.0;

    @Column(length = 500)
    private String hfApiToken = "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";

    private Integer aiGenerationLimitPerUser = 5;

    @Column(length = 2000)
    private String aiBlacklistedWords = "nude, sex, porn, guns, penis, naked, explicit, erotica, bdsm, vagina, breasts, boobs, asshole, slut, whore, bondage, blood, bloody, kill, murder, knife, weapon, decapitate, dead, slaughter, terror, explosion, war, gore, nazi, swastika, racist, slave, fascism, terrorist, hitler, kkk, trump, biden, putin, propaganda, politician, election ";

    // --- SETĂRI SECURITATE CIBERNETICĂ ---
    private Integer ipsTriggerLimit = 5;
    private Integer banDurationHours = 24;
    private Boolean wafStrictMode = true;
    private Integer securityLogRetentionDays = 30;

    // --- SETĂRI E-COMMERCE & FINANCIAR ---
    private Double standardDeliveryFee = 20.0;
    private Double freeDeliveryThreshold = 250.0;
    private Double vatPercentage = 19.0;

    // --- SETĂRI PLATFORMĂ GENERALĂ ---
    @Column(length = 255)
    private String announcementBarText = "Bine ai venit! Transport gratuit la comenzi peste 250 RON.";

    private Boolean maintenanceMode = false;

    // --- GETTERS ȘI SETTERS ---
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Double getPersonalizationFee() { return personalizationFee; }
    public void setPersonalizationFee(Double personalizationFee) { this.personalizationFee = personalizationFee; }

    public String getHfApiToken() { return hfApiToken; }
    public void setHfApiToken(String hfApiToken) { this.hfApiToken = hfApiToken; }

    public Integer getAiGenerationLimitPerUser() { return aiGenerationLimitPerUser; }
    public void setAiGenerationLimitPerUser(Integer aiGenerationLimitPerUser) { this.aiGenerationLimitPerUser = aiGenerationLimitPerUser; }

    public String getAiBlacklistedWords() { return aiBlacklistedWords; }
    public void setAiBlacklistedWords(String aiBlacklistedWords) { this.aiBlacklistedWords = aiBlacklistedWords; }

    public Integer getIpsTriggerLimit() { return ipsTriggerLimit; }
    public void setIpsTriggerLimit(Integer ipsTriggerLimit) { this.ipsTriggerLimit = ipsTriggerLimit; }

    public Integer getBanDurationHours() { return banDurationHours; }
    public void setBanDurationHours(Integer banDurationHours) { this.banDurationHours = banDurationHours; }

    public Boolean getWafStrictMode() { return wafStrictMode; }
    public void setWafStrictMode(Boolean wafStrictMode) { this.wafStrictMode = wafStrictMode; }

    public Integer getSecurityLogRetentionDays() { return securityLogRetentionDays; }
    public void setSecurityLogRetentionDays(Integer securityLogRetentionDays) { this.securityLogRetentionDays = securityLogRetentionDays; }

    public Double getStandardDeliveryFee() { return standardDeliveryFee; }
    public void setStandardDeliveryFee(Double standardDeliveryFee) { this.standardDeliveryFee = standardDeliveryFee; }

    public Double getFreeDeliveryThreshold() { return freeDeliveryThreshold; }
    public void setFreeDeliveryThreshold(Double freeDeliveryThreshold) { this.freeDeliveryThreshold = freeDeliveryThreshold; }

    public Double getVatPercentage() { return vatPercentage; }
    public void setVatPercentage(Double vatPercentage) { this.vatPercentage = vatPercentage; }

    public String getAnnouncementBarText() { return announcementBarText; }
    public void setAnnouncementBarText(String announcementBarText) { this.announcementBarText = announcementBarText; }

    public Boolean getMaintenanceMode() { return maintenanceMode; }
    public void setMaintenanceMode(Boolean maintenanceMode) { this.maintenanceMode = maintenanceMode; }
}