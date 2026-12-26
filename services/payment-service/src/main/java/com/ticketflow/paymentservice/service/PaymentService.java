package com.ticketflow.paymentservice.service;

import com.ticketflow.paymentservice.client.BookingClient;
import com.ticketflow.paymentservice.gateway.PaymentGateway;
import com.ticketflow.paymentservice.domain.Payment;
import com.ticketflow.paymentservice.repo.PaymentRepository;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    private final PaymentGateway gateway;
    private final PaymentRepository repo;
    private final KafkaTemplate<String, Object> kafka;
    private final BookingClient bookings;

    public PaymentService(PaymentRepository r, KafkaTemplate<String, Object> k, BookingClient b, PaymentGateway g) {
        gateway = g;
        repo = r;
        kafka = k;
        bookings = b;
    }

    @Transactional
    public Payment pay(Long bookingId, boolean success) {
        var old = repo.findByBookingId(bookingId);
        if (old.isPresent()) return old.get();
        var booking = bookings.get(bookingId);
        if (!"PENDING_PAYMENT".equals(booking.status())) throw new IllegalStateException(
            "Cette réservation n'attend plus de paiement"
        );
        if (booking.expiresAt() != null && booking.expiresAt().isBefore(java.time.Instant.now())) {
            throw new IllegalStateException("La réservation a expiré");
        }
        boolean succeeded = gateway.charge(bookingId, booking.totalPrice(), success);
        Payment p = repo.save(
            new Payment(bookingId, booking.customerId(), booking.totalPrice(), succeeded ? "SUCCEEDED" : "FAILED")
        );
        kafka.send(
            "payment-events",
            bookingId.toString(),
            Map.of(
                "eventType",
                succeeded ? "PAYMENT_SUCCEEDED" : "PAYMENT_FAILED",
                "bookingId",
                bookingId,
                "customerId",
                booking.customerId(),
                "amount",
                booking.totalPrice(),
                "paymentReference",
                p.getReference()
            )
        );
        return p;
    }

    @Transactional
    public void refund(Long bookingId) {
        // Absent : l'exception fait rejouer le message Kafka
        Payment p = repo.findByBookingId(bookingId).orElseThrow();
        p.refund();
    }
}
