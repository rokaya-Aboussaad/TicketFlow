package com.ticketflow.notificationservice.client;

import java.util.Map;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "customer-service")
public interface CustomerClient {
    @GetMapping("/internal/customers/{id}/preferences")
    Map<String, Boolean> preferences(@PathVariable("id") Long id);
}
