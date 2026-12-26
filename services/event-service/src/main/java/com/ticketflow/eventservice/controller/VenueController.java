package com.ticketflow.eventservice.controller;

import com.ticketflow.eventservice.domain.Venue;
import com.ticketflow.eventservice.dto.VenueRequest;
import com.ticketflow.eventservice.service.VenueService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

// TODO étape sécurité : réserver les modifications aux gestionnaires
@RestController
@RequestMapping("/api/v1/venues")
public class VenueController {

    private final VenueService service;

    public VenueController(VenueService service) {
        this.service = service;
    }

    @GetMapping
    public List<Venue> all() {
        return service.all();
    }

    @GetMapping("/{id}")
    public Venue get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Venue create(@Valid @RequestBody VenueRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public Venue update(@PathVariable Long id, @Valid @RequestBody VenueRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
