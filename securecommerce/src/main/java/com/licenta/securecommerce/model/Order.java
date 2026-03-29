package com.licenta.securecommerce.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "customer_orders") // Evităm numele "orders" pentru că e cuvânt rezervat în SQL
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String customerName;
    private String email;
    private String address;
    private double totalAmount;

    private String orderStatus; // "Nouă", "În procesare", "Expediată"
    private java.time.LocalDateTime orderDate = java.time.LocalDateTime.now();

    @Column(length = 1000)
    private String orderDetails; // Aici salvăm un text scurt cu ce conține comanda (ex: 1x Tricou alb)

    private String customDesignImage; // Numele pozei personalizate ca să știi ce să printezi

    // --- Constructor implicit ---
    public Order() {
        this.orderDate = LocalDateTime.now();
        this.orderStatus = "Nouă";
    }

    // --- Getters și Setters ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }

    public String getOrderStatus() { return orderStatus; }
    public void setOrderStatus(String orderStatus) { this.orderStatus = orderStatus; }

    public LocalDateTime getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDateTime orderDate) { this.orderDate = orderDate; }

    public String getOrderDetails() { return orderDetails; }
    public void setOrderDetails(String orderDetails) { this.orderDetails = orderDetails; }

    public String getCustomDesignImage() { return customDesignImage; }
    public void setCustomDesignImage(String customDesignImage) { this.customDesignImage = customDesignImage; }
}
