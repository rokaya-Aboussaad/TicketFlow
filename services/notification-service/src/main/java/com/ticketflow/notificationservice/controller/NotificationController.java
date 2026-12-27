package com.ticketflow.notificationservice.controller;

import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final com.ticketflow.notificationservice.repo.NotificationRepository repo;

    public NotificationController(com.ticketflow.notificationservice.repo.NotificationRepository repo) {
        this.repo = repo;
    }

    @GetMapping("/booking/{id}")
    public java.util.List<com.ticketflow.notificationservice.domain.NotificationRequest> byBooking(
        @org.springframework.web.bind.annotation.PathVariable Long id
    ) {
        return repo.findByBookingId(id);
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "mode", "console-adapter");
    }
}
