package com.licenta.securecommerce.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", referencedColumnName = "category_id")
    private Category category;

    private double price;
    private double weight;

    @Column(length = 1000)
    private String description;

    private String imageName;
    // --- NOU: POZE EXTRA PENTRU GALERIE ---
    private String imageName2;
    private String imageName3;
    private String imageName4;
    private String tags;

    // ==========================================
    // CÂMPURI NOI PENTRU E-COMMERCE AVANSAT
    // ==========================================

    // Numărul Matricol (Stock Keeping Unit)
    private String sku;

    // Insignă automată
    private boolean isNewProduct = true;

    // Gestiune Stocuri per Mărime
    private int stockXS = 0;
    private int stockS = 0;
    private int stockM = 0;
    private int stockL = 0;
    private int stockXL = 0;

    // Metodă utilitară pentru a verifica rapid dacă produsul mai există în stoc
    public boolean isOutOfStock() {
        return (stockXS + stockS + stockM + stockL + stockXL) <= 0;
    }
}