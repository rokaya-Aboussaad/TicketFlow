package com.ticketflow.eventservice.repo;

import com.ticketflow.eventservice.domain.Venue;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VenueRepository extends JpaRepository<Venue, Long> {}
