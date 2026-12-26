package com.ticketflow.eventservice.controller;

import com.ticketflow.eventservice.service.EventService;
import java.util.Map;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Appels entre services uniquement : aucune route du Gateway ne pointe vers /internal
@RestController
@RequestMapping("/internal/events")
public class InternalEventController {

    private final EventService service;

    public InternalEventController(EventService service) {
        this.service = service;
    }

    @PostMapping("/{id}/reservations")
    public Map<String, Object> reserve(@PathVariable Long id, @RequestParam int quantity, @RequestParam(required = false) Long tierId) {
        service.reserve(id, quantity, tierId);
        return Map.of("eventId", id, "reserved", quantity);
    }

    @PostMapping("/{id}/releases")
    public Map<String, Object> release(@PathVariable Long id, @RequestParam int quantity, @RequestParam(required = false) Long tierId) {
        service.release(id, quantity, tierId);
        return Map.of("eventId", id, "released", quantity);
    }
}
