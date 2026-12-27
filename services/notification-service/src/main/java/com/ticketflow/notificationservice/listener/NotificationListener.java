package com.ticketflow.notificationservice.listener;

import com.ticketflow.notificationservice.service.NotificationService;
import java.util.Map;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationListener {

    private final NotificationService notifications;

    public NotificationListener(NotificationService notifications) {
        this.notifications = notifications;
    }

    @KafkaListener(topics = "booking-confirmed", groupId = "notification-service")
    public void bookingConfirmed(Map<String, Object> event) {
        Long booking = number(event, "bookingId");
        notifications.notify(
            "booking-confirmed:" + booking,
            number(event, "customerId"),
            booking,
            "Votre réservation " + booking + " est confirmée."
        );
    }

    @KafkaListener(topics = "payment-events", groupId = "notification-service")
    public void paymentEvent(Map<String, Object> event) {
        // Le succès est annoncé par la confirmation de réservation
        if (!"PAYMENT_FAILED".equals(event.get("eventType"))) return;
        Long booking = number(event, "bookingId");
        notifications.notify(
            "payment-failed:" + booking,
            number(event, "customerId"),
            booking,
            "Le paiement de la réservation " + booking + " a échoué."
        );
    }

    private static Long number(Map<String, Object> event, String key) {
        return Long.valueOf(event.get(key).toString());
    }
}
