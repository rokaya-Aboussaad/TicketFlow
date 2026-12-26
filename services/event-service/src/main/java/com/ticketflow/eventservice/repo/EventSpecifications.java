package com.ticketflow.eventservice.repo;

import com.ticketflow.eventservice.domain.Event;
import com.ticketflow.eventservice.dto.EventFilter;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class EventSpecifications {

    private EventSpecifications() {}

    // Le catalogue public ne contient que les événements publiés
    public static Specification<Event> published(EventFilter f) {
        return (event, query, cb) -> {
            var predicates = new ArrayList<Predicate>();
            predicates.add(cb.equal(event.get("status"), "PUBLISHED"));
            if (f.q() != null && !f.q().isBlank()) {
                String like = "%" + f.q().trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(event.<String>get("title")), like),
                    cb.like(cb.lower(event.<String>get("description")), like)
                ));
            }
            if (f.venue() != null && !f.venue().isBlank()) {
                String like = "%" + f.venue().trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.like(cb.lower(event.<String>get("venue")), like));
            }
            if (f.from() != null) predicates.add(cb.greaterThanOrEqualTo(event.<LocalDateTime>get("startsAt"), f.from()));
            if (f.to() != null) predicates.add(cb.lessThanOrEqualTo(event.<LocalDateTime>get("startsAt"), f.to()));
            if (f.minPrice() != null) predicates.add(cb.greaterThanOrEqualTo(event.<BigDecimal>get("price"), f.minPrice()));
            if (f.maxPrice() != null) predicates.add(cb.lessThanOrEqualTo(event.<BigDecimal>get("price"), f.maxPrice()));
            if (f.city() != null && !f.city().isBlank()) {
                predicates.add(cb.equal(cb.lower(event.<String>get("city")), f.city().trim().toLowerCase(Locale.ROOT)));
            }
            if (f.categoryId() != null) predicates.add(cb.equal(event.get("category").get("id"), f.categoryId()));
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
