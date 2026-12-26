package com.ticketflow.eventservice.service;

import com.ticketflow.eventservice.domain.Venue;
import com.ticketflow.eventservice.dto.VenueRequest;
import com.ticketflow.eventservice.repo.EventRepository;
import com.ticketflow.eventservice.repo.VenueRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class VenueService {

    private final VenueRepository venues;
    private final EventRepository events;

    public VenueService(VenueRepository venues, EventRepository events) {
        this.venues = venues;
        this.events = events;
    }

    public List<Venue> all() {
        return venues.findAll(Sort.by("city", "name"));
    }

    public Venue get(Long id) {
        return venues
            .findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lieu introuvable"));
    }

    public Venue create(VenueRequest r) {
        return venues.save(new Venue(r.name(), r.address(), r.city(), r.capacity()));
    }

    @Transactional
    public Venue update(Long id, VenueRequest r) {
        Venue venue = get(id);
        var linked = events.findByLocationId(id);
        if (linked.stream().anyMatch(e -> e.getCapacity() > r.capacity())) {
            throw new IllegalStateException("Un événement de ce lieu dépasse la nouvelle capacité");
        }
        venue.update(r.name(), r.address(), r.city(), r.capacity());
        linked.forEach(e -> e.locate(venue));
        return venue;
    }

    public void delete(Long id) {
        Venue venue = get(id);
        if (!events.findByLocationId(id).isEmpty()) {
            throw new IllegalStateException("Ce lieu est utilisé par au moins un événement");
        }
        venues.delete(venue);
    }
}
