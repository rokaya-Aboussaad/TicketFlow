package com.ticketflow.bookingservice.listener;

import com.ticketflow.bookingservice.domain.Booking;
import com.ticketflow.bookingservice.service.BookingService;
import java.util.HashMap;
import java.util.Map;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class PaymentEventListener {

    private final BookingService bookings;
    private final KafkaTemplate<String, Object> kafka;

    public PaymentEventListener(BookingService b, KafkaTemplate<String, Object> k) {
        bookings = b;
        kafka = k;
    }

    @KafkaListener(topics = "payment-events", groupId = "booking-service")
    public void onPayment(Map<String, Object> e) {
        Long id = Long.valueOf(e.get("bookingId").toString());
        if ("PAYMENT_FAILED".equals(e.get("eventType"))) {
            bookings.paymentFailed(id);
            return;
        }
        if (!"PAYMENT_SUCCEEDED".equals(e.get("eventType"))) return;
        Booking b;
        try {
            b = bookings.confirm(id);
        } catch (IllegalStateException ex) {
            // Payé trop tard (expirée ou annulée) : on demande le remboursement
            kafka.send("refund-requests", id.toString(), Map.of("bookingId", id));
            return;
        }
        // HashMap car tierId est absent pour un événement sans catégorie
        var confirmed = new HashMap<String, Object>();
        confirmed.put("bookingId", id);
        confirmed.put("customerId", b.getCustomerId());
        confirmed.put("eventId", b.getEventId());
        confirmed.put("quantity", b.getQuantity());
        confirmed.put("totalPrice", b.getTotalPrice());
        if (b.getTierId() != null) confirmed.put("tierId", b.getTierId());
        kafka.send("booking-confirmed", id.toString(), confirmed);
    }
}
