package com.licenta.securecommerce.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Data;

@Entity
@Data
public class Voucher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String code; // Codul text (ex: "REDUCERE10")

    private int discountPercentage; // Procentul (ex: 10 pentru 10%)

    private boolean active = true; // Dacă voucherul mai este valabil sau a fost dezactivat
}