package com.ticketflow.eventservice.service;

import com.ticketflow.eventservice.domain.Category;
import com.ticketflow.eventservice.domain.Venue;
import com.ticketflow.eventservice.domain.TicketTier;
import com.ticketflow.eventservice.dto.TierRequest;
import com.ticketflow.eventservice.repo.TicketTierRepository;
import com.ticketflow.eventservice.repo.VenueRepository;
import com.ticketflow.eventservice.repo.CategoryRepository;
import com.ticketflow.eventservice.dto.EventFilter;
import com.ticketflow.eventservice.dto.EventPage;
import com.ticketflow.eventservice.repo.EventSpecifications;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import com.ticketflow.eventservice.domain.Event;
import com.ticketflow.eventservice.dto.EventRequest;
import com.ticketflow.eventservice.repo.EventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventService {

    private final EventRepository repo;

    private final CategoryRepository categories;

    private final VenueRepository venues;
    private final TicketTierRepository tiers;

    public EventService(EventRepository r, CategoryRepository c, VenueRepository v, TicketTierRepository t) {
        tiers = t;
        repo = r;
        categories = c;
        venues = v;
    }

    // Retourne le lieu choisi (ou null) après contrôle du nom et de la capacité
    private Venue location(EventRequest r) {
        if (r.venueId() == null) {
            if (r.venue() == null || r.venue().isBlank()) {
                throw new IllegalArgumentException("venue ou venueId est obligatoire");
            }
            return null;
        }
        Venue v = venues.findById(r.venueId()).orElseThrow(() -> new IllegalArgumentException("Lieu inconnu"));
        if (r.capacity() > v.getCapacity()) {
            throw new IllegalArgumentException("La capacité dépasse celle du lieu");
        }
        return v;
    }

    private Category category(Long id) {
        if (id == null) return null;
        return categories.findById(id).orElseThrow(() -> new IllegalArgumentException("Catégorie inconnue"));
    }

    public EventPage search(EventFilter filter, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("page doit être positive et size comprise entre 1 et 100");
        }
        if (filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
            throw new IllegalArgumentException("from doit précéder to");
        }
        if (filter.minPrice() != null && filter.maxPrice() != null && filter.minPrice().compareTo(filter.maxPrice()) > 0) {
            throw new IllegalArgumentException("minPrice doit être inférieur ou égal à maxPrice");
        }
        var pageable = PageRequest.of(page, size, Sort.by("startsAt").and(Sort.by("id")));
        return EventPage.from(repo.findAll(EventSpecifications.published(filter), pageable));
    }

    public java.util.List<Event> latest() {
        return repo.findAll(PageRequest.of(0, 100, Sort.by("id").descending())).getContent();
    }

    // Consultation publique : un brouillon ou un événement retiré répond 404
    public Event getPublished(Long id) {
        Event e = get(id);
        if (!"PUBLISHED".equals(e.getStatus())) {
            throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_FOUND,
                "Événement introuvable"
            );
        }
        return e;
    }

    @Transactional
    public Event publish(Long id) {
        Event e = get(id);
        e.publish();
        return e;
    }

    @Transactional
    public Event close(Long id) {
        Event e = get(id);
        e.close();
        return e;
    }

    @Transactional
    public Event archive(Long id) {
        Event e = get(id);
        e.archive();
        return e;
    }

    public Event get(Long id) {
        return repo
            .findById(id)
            .orElseThrow(() ->
                new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND,
                    "Événement introuvable"
                )
            );
    }

    public Event create(EventRequest r) {
        if (!r.endsAt().isAfter(r.startsAt())) throw new IllegalArgumentException(
            "La date de fin doit suivre la date de début"
        );
        Venue location = location(r);
        Event created = new Event(r.title(), r.description(), r.venue(), r.startsAt(), r.endsAt(), r.capacity(), r.price());
        created.classify(r.city(), category(r.categoryId()));
        created.locate(location);
        return repo.save(created);
    }

    @Transactional
    public Event update(Long id, EventRequest r) {
        repo.findForUpdate(id);
        Event e = get(id);
        if ("ARCHIVED".equals(e.getStatus())) throw new IllegalStateException("Un événement archivé n'est plus modifiable");
        if (r.capacity() < e.totalTierQuota()) {
            throw new IllegalArgumentException("La capacité est inférieure au total des catégories de billets");
        }
        Venue location = location(r);
        e.update(r.title(), r.description(), r.venue(), r.startsAt(), r.endsAt(), r.capacity(), r.price());
        e.classify(r.city(), category(r.categoryId()));
        e.locate(location);
        return repo.save(e);
    }

    public void delete(Long id) {
        Event e = get(id);
        e.requireStatus("DRAFT");
        repo.delete(e);
    }

    @Transactional
    public TicketTier addTier(Long eventId, TierRequest r) {
        Event e = get(eventId);
        e.requireStatus("DRAFT");
        if (e.totalTierQuota() + r.quota() > e.getCapacity()) {
            throw new IllegalArgumentException("Le total des catégories dépasse la capacité de l'événement");
        }
        return tiers.save(new TicketTier(e, r.name(), r.price(), r.quota()));
    }

    // Si une des deux mises à jour échoue, la transaction annule les deux
    @Transactional
    public void reserve(Long id, int q, Long tierId) {
        if (q < 1) throw new IllegalStateException("Quantité invalide");
        if (tierId == null) {
            if (tiers.existsByEventId(id)) throw new IllegalStateException("tierId est obligatoire pour cet événement");
        } else if (tiers.reserve(tierId, id, q) != 1) {
            throw new IllegalStateException("Places indisponibles dans cette catégorie");
        }
        if (repo.reserve(id, q) != 1) throw new IllegalStateException("Places indisponibles ou événement non publié");
    }

    @Transactional
    public void release(Long id, int q, Long tierId) {
        if (tierId != null) tiers.release(tierId, id, q);
        repo.release(id, q);
    }
}
