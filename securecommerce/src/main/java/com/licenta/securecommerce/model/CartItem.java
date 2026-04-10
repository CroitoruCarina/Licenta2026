package com.licenta.securecommerce.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Legătura cu Produsul de pe raft
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id", referencedColumnName = "id")
    private Product product;

    // Legătura cu Clientul
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id")
    private User user;

    // Selecția clientului
    private String size;
    private int quantity = 1;

    // Salvăm designul generat de AI/Canvas (format Base64, e foarte lung)
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String customImageBase64;
}