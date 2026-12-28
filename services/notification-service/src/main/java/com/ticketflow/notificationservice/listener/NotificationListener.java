package com.ticketflow.notificationservice.listener;

import com.ticketflow.notificationservice.client.CustomerClient;
import com.ticketflow.notificationservice.service.NotificationService;
import java.util.Map;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationListener {

    private final NotificationService notifications;

    private final CustomerClient customers;

    public NotificationListener(NotificationService notifications, CustomerClient customers) {
        this.notifications = notifications;
        this.customers = customers;
    }

    // Si customer-service est indisponible, l'exception fait rejouer le message
    private void send(String key, Long customer, Long booking, String message) {
        if (Boolean.FALSE.equals(customers.preferences(customer).get("notificationsEnabled"))) return;
        notifications.notify(key, customer, booking, message);
    }

    @KafkaListener(topics = "booking-confirmed", groupId = "notification-service")
    public void bookingConfirmed(Map<String, Object> event) {
        Long booking = number(event, "bookingId");
        send(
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
        send(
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
