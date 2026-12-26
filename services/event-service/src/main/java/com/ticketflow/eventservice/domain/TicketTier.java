package com.ticketflow.eventservice.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "ticket_tiers")
public class TicketTier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id")
    private Event event;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private Integer quota;

    @Column(nullable = false)
    private Integer availableSeats;

    protected TicketTier() {}

    public TicketTier(Event event, String name, BigDecimal price, Integer quota) {
        this.event = event;
        this.name = name;
        this.price = price;
        this.quota = quota;
        this.availableSeats = quota;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public Integer getQuota() {
        return quota;
    }

    public Integer getAvailableSeats() {
        return availableSeats;
    }
}
