package com.ticketflow.paymentservice.gateway;

import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class SimulatedPaymentGateway implements PaymentGateway {

    @Override
    public boolean charge(Long bookingId, BigDecimal amount, boolean simulateSuccess) {
        return simulateSuccess;
    }
}
