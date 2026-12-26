package com.ticketflow.paymentservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ticketflow.paymentservice.client.BookingClient;
import com.ticketflow.paymentservice.domain.Payment;
import com.ticketflow.paymentservice.gateway.SimulatedPaymentGateway;
import com.ticketflow.paymentservice.repo.PaymentRepository;
import com.ticketflow.paymentservice.service.PaymentService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

class PaymentServiceTest {

    private final PaymentRepository repo = mock(PaymentRepository.class);
    private final BookingClient bookings = mock(BookingClient.class);

    @SuppressWarnings("unchecked")
    private final PaymentService service = new PaymentService(
        repo, mock(KafkaTemplate.class), bookings, new SimulatedPaymentGateway());

    @Test
    void refusesExpiredBooking() {
        when(bookings.get(1L)).thenReturn(new BookingClient.BookingView(
            1L, 1L, 1L, 1, BigDecimal.TEN, BigDecimal.TEN, "PENDING_PAYMENT", Instant.now().minusSeconds(5)));

        assertThrows(IllegalStateException.class, () -> service.pay(1L, true));

        verify(repo, never()).save(any());
    }

    @Test
    void refundsASuccessfulPayment() {
        var payment = new Payment(1L, 1L, BigDecimal.TEN, "SUCCEEDED");
        when(repo.findByBookingId(1L)).thenReturn(Optional.of(payment));

        service.refund(1L);

        assertEquals("REFUNDED", payment.getStatus());
    }
}
