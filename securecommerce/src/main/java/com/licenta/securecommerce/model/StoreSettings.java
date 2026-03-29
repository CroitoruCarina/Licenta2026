package com.licenta.securecommerce.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Data;

@Entity
@Data
public class StoreSettings {

    @Id
    private Integer id = 1; // Vom avea mereu un singur rând în acest tabel

    private Double personalizationFee; // Taxa de personalizare (ex: 50.0)

    private String hfApiToken; // Token-ul secret pentru inteligența artificială

    public StoreSettings() {
        // Valori default dacă tabelul e gol
        this.personalizationFee = 50.0;
        this.hfApiToken = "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";
    }
}