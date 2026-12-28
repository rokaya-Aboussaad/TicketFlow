package com.ticketflow.customerservice.controllers;

import com.ticketflow.customerservice.dto.CustomerResponse;
import com.ticketflow.customerservice.service.CustomerService;
import java.util.HashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/customers")
public class InternalCustomerController {

    private final CustomerService service;

    public InternalCustomerController(CustomerService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    CustomerResponse get(@PathVariable Long id) {
        return CustomerResponse.from(service.get(id));
    }

    @GetMapping("/{id}/preferences")
    Map<String, Boolean> preferences(@PathVariable Long id) {
        return Map.of("notificationsEnabled", service.wantsNotifications(id));
    }

    // id vaut null si le compte n'a pas encore de profil
    @GetMapping("/by-subject/{subject}")
    Map<String, Long> bySubject(@PathVariable String subject) {
        var result = new HashMap<String, Long>();
        result.put("id", service.idForAccount(subject));
        return result;
    }
}
