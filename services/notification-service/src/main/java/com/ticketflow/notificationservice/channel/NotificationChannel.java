package com.ticketflow.notificationservice.channel;

// Un adaptateur e-mail ou Telegram implémentera ce contrat
public interface NotificationChannel {
    String name();

    void send(Long customerId, String message);
}
