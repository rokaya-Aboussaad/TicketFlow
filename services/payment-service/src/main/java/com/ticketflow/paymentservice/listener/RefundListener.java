package com.ticketflow.paymentservice.listener;

import com.ticketflow.paymentservice.service.PaymentService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class RefundListener {

    private final PaymentService payments;

    public RefundListener(PaymentService payments) {
        this.payments = payments;
    }

    // Seule la clé (identifiant de réservation) est utile
    @KafkaListener(topics = "refund-requests", groupId = "payment-service", properties = "auto.offset.reset=earliest")
    public void onRefund(ConsumerRecord<String, String> record) {
        payments.refund(Long.valueOf(record.key()));
    }
}
