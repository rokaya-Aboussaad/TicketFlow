package com.ticketflow.eventservice.controller;

import com.ticketflow.eventservice.dto.EventFilter;
import com.ticketflow.eventservice.dto.EventPage;
import com.ticketflow.eventservice.domain.Event;
import com.ticketflow.eventservice.dto.EventRequest;
import com.ticketflow.eventservice.service.EventService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/v1/events")
public class EventController {

    private final EventService service;

    // Injection de dépendance propre via le constructeur
    public EventController(EventService service) {
        this.service = service;
    }

    @GetMapping
    public EventPage search(
        EventFilter filter,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return service.search(filter, page, size);
    }

    // Tous les statuts ; réservé aux organisateurs et admins par le Gateway
    @GetMapping("/manage")
    public java.util.List<Event> manage() {
        return service.latest();
    }

    @GetMapping("/{id}")
    public Event get(@PathVariable Long id) {
        return service.getPublished(id);
    }

    // TODO étape sécurité : réserver les opérations de gestion aux organisateurs
    @PostMapping("/{id}/tiers")
    @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    public com.ticketflow.eventservice.domain.TicketTier addTier(
        @PathVariable Long id,
        @jakarta.validation.Valid @RequestBody com.ticketflow.eventservice.dto.TierRequest request
    ) {
        return service.addTier(id, request);
    }

    @PostMapping("/{id}/publish")
    public Event publish(@PathVariable Long id) {
        return service.publish(id);
    }

    @PostMapping("/{id}/close")
    public Event close(@PathVariable Long id) {
        return service.close(id);
    }

    @PostMapping("/{id}/archive")
    public Event archive(@PathVariable Long id) {
        return service.archive(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Event create(@Valid @RequestBody EventRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public Event update(@PathVariable Long id, @Valid @RequestBody EventRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
