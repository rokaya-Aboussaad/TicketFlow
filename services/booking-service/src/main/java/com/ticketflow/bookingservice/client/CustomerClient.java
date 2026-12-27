package com.ticketflow.bookingservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "customer-service")
public interface CustomerClient {
    @GetMapping("/internal/customers/{id}")
    Object getCustomer(@PathVariable("id") Long id);

    @GetMapping("/internal/customers/by-subject/{subject}")
    CustomerRef bySubject(@PathVariable("subject") String subject);

    record CustomerRef(Long id) {}
}
