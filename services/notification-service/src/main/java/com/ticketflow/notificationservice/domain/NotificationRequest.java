package com.ticketflow.notificationservice.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notification_requests")
public class NotificationRequest {

    public static final int MAX_ATTEMPTS = 3;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Identifie l'événement métier : empêche les doublons
    @Column(nullable = false, unique = true)
    private String eventKey;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false)
    private Long bookingId;

    @Column(nullable = false)
    private String message;

    @Column(nullable = false)
    private String channel;

    @Column(nullable = false)
    private String status = "PENDING";

    private int attempts;
    private String lastError;
    private Instant createdAt = Instant.now();
    private Instant sentAt;

    protected NotificationRequest() {}

    public NotificationRequest(String eventKey, Long customerId, Long bookingId, String message, String channel) {
        this.eventKey = eventKey;
        this.customerId = customerId;
        this.bookingId = bookingId;
        this.message = message;
        this.channel = channel;
    }

    public void sent() {
        attempts++;
        status = "SENT";
        lastError = null;
        sentAt = Instant.now();
    }

    // Seul le type d'erreur est conservé, pour ne pas stocker de données sensibles
    public void failed(String error) {
        attempts++;
        status = attempts >= MAX_ATTEMPTS ? "ABANDONED" : "FAILED";
        lastError = error;
    }

    public Long getId() {
        return id;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public String getMessage() {
        return message;
    }

    public String getChannel() {
        return channel;
    }

    public String getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}
