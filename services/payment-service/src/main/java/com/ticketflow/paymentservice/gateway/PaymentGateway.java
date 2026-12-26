package com.ticketflow.paymentservice.gateway;

import java.math.BigDecimal;

// Un prestataire réel remplacera la simulation en implémentant ce contrat
public interface PaymentGateway {
    boolean charge(Long bookingId, BigDecimal amount, boolean simulateSuccess);
}
