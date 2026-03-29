package com.licenta.securecommerce.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "security_logs")
public class SecurityLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime timestamp;

    private String attackType; // ex: "XSS", "SQL Injection", "Path Traversal"

    private String ipAddress; // IP-ul de unde a venit atacul

    @Column(length = 500)
    private String maliciousPayload; // Ce a incercat hackerul sa scrie (ex: <script>alert(1)</script>)

    private String endpointVizat; // Pagina unde a incercat atacul (ex: /payNow sau /shop)

    private String severity; // "HIGH", "MEDIUM", "LOW"

    public SecurityLog() {
        this.timestamp = LocalDateTime.now();
    }

    public SecurityLog(String attackType, String ipAddress, String maliciousPayload, String endpointVizat, String severity) {
        this.timestamp = LocalDateTime.now();
        this.attackType = attackType;
        this.ipAddress = ipAddress;
        this.maliciousPayload = maliciousPayload;
        this.endpointVizat = endpointVizat;
        this.severity = severity;
    }

    // --- Getters și Setters ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public String getAttackType() { return attackType; }
    public void setAttackType(String attackType) { this.attackType = attackType; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public String getMaliciousPayload() { return maliciousPayload; }
    public void setMaliciousPayload(String maliciousPayload) { this.maliciousPayload = maliciousPayload; }

    public String getEndpointVizat() { return endpointVizat; }
    public void setEndpointVizat(String endpointVizat) { this.endpointVizat = endpointVizat; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
}