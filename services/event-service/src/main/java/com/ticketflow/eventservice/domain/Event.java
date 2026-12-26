package com.ticketflow.eventservice.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "events")
@org.hibernate.annotations.DynamicUpdate
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(length = 2000)
    private String description;

    private String venue;
    private String city;

    @ManyToOne
    @JoinColumn(name = "venue_id")
    private Venue location;

    @ManyToOne
    @JoinColumn(name = "category_id")
    private Category category;
    private LocalDateTime startsAt;
    private LocalDateTime endsAt;

    @Column(nullable = false)
    private Integer capacity;

    @Column(nullable = false)
    private Integer availableSeats;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private String status = "DRAFT";

    @OneToMany(mappedBy = "event", fetch = FetchType.EAGER, cascade = CascadeType.REMOVE)
    @OrderBy("id")
    private java.util.List<TicketTier> tiers = new java.util.ArrayList<>();

    protected Event() {}

    public Event(
        String title,
        String description,
        String venue,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        Integer capacity,
        BigDecimal price
    ) {
        this.title = title;
        this.description = description;
        this.venue = venue;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.capacity = capacity;
        this.availableSeats = capacity;
        this.price = price;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getVenue() {
        return venue;
    }

    public LocalDateTime getStartsAt() {
        return startsAt;
    }

    public LocalDateTime getEndsAt() {
        return endsAt;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public Integer getAvailableSeats() {
        return availableSeats;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public String getStatus() {
        return status;
    }

    public void update(
        String title,
        String description,
        String venue,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        Integer capacity,
        BigDecimal price
    ) {
        if (capacity < this.capacity - this.availableSeats) throw new IllegalArgumentException(
            "La capacité ne peut être inférieure aux places déjà réservées"
        );
        int sold = this.capacity - this.availableSeats;
        this.title = title;
        this.description = description;
        this.venue = venue;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.capacity = capacity;
        this.availableSeats = capacity - sold;
        this.price = price;
    }

    public void classify(String city, Category category) {
        this.city = city;
        this.category = category;
    }

    public String getCity() {
        return city;
    }

    public Category getCategory() {
        return category;
    }

    // Le nom et la ville sont recopiés pour les filtres du catalogue
    public void locate(Venue location) {
        this.location = location;
        if (location != null) {
            this.venue = location.getName();
            this.city = location.getCity();
        }
    }

    public Venue getLocation() {
        return location;
    }

    public java.util.List<TicketTier> getTiers() {
        return tiers;
    }

    public int totalTierQuota() {
        return tiers.stream().mapToInt(TicketTier::getQuota).sum();
    }

    public void publish() {
        requireStatus("DRAFT");
        status = "PUBLISHED";
    }

    public void close() {
        requireStatus("PUBLISHED");
        status = "CLOSED";
    }

    public void archive() {
        if (!"DRAFT".equals(status) && !"CLOSED".equals(status)) {
            throw new IllegalStateException("Seul un brouillon ou un événement fermé peut être archivé");
        }
        status = "ARCHIVED";
    }

    public void requireStatus(String expected) {
        if (!expected.equals(status)) {
            throw new IllegalStateException("Action impossible : l'événement est au statut " + status);
        }
    }

    public boolean reserve(int quantity) {
        if (!"PUBLISHED".equals(status) || quantity < 1 || availableSeats < quantity) return false;
        availableSeats -= quantity;
        return true;
    }

    public void release(int quantity) {
        availableSeats = Math.min(capacity, availableSeats + quantity);
    }
}
