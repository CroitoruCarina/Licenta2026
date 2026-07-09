package com.licenta.securecommerce.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Data;
import java.time.LocalDateTime;

@Entity //clasa tabel in baza de date pt hibernate
@Data
public class BlackListedIP {
    @Id //cheia primara
    @GeneratedValue(strategy = GenerationType.IDENTITY) //id-ul se genereaza automat de MySQL
    private Long id;

    private String ipAddress;
    private String reason;
    private LocalDateTime dateAdded = LocalDateTime.now();
}