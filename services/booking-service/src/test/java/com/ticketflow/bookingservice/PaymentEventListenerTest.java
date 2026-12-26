package com.ticketflow.bookingservice;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ticketflow.bookingservice.listener.PaymentEventListener;
import com.ticketflow.bookingservice.service.BookingService;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

class PaymentEventListenerTest {

    @Test
    @SuppressWarnings("unchecked")
    void latePaymentAsksForRefund() {
        BookingService bookings = mock(BookingService.class);
        KafkaTemplate<String, Object> kafka = mock(KafkaTemplate.class);
        when(bookings.confirm(9L)).thenThrow(new IllegalStateException("expirée"));

        new PaymentEventListener(bookings, kafka).onPayment(Map.of("eventType", "PAYMENT_SUCCEEDED", "bookingId", 9));

        verify(kafka).send(eq("refund-requests"), eq("9"), any());
        verify(kafka, never()).send(eq("booking-confirmed"), any(), any());
    }
}
