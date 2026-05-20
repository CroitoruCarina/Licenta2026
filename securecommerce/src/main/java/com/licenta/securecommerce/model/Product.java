package com.licenta.securecommerce.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class Product
{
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
    private String imageName2;
    private String tags;
    private String sku;
    private boolean isNewProduct = true;
    private int stockXS = 0;
    private int stockS = 0;
    private int stockM = 0;
    private int stockL = 0;
    private int stockXL = 0;

    public boolean isOutOfStock()
    {
        return (stockXS + stockS + stockM + stockL + stockXL) <= 0;
    }
}