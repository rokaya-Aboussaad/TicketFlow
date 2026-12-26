package com.ticketflow.eventservice.repo;

import com.ticketflow.eventservice.domain.TicketTier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TicketTierRepository extends JpaRepository<TicketTier, Long> {
    boolean existsByEventId(Long eventId);

    @Modifying
    @Query(
        "update TicketTier t set t.availableSeats=t.availableSeats-:q where t.id=:id and t.event.id=:eventId and t.availableSeats>=:q"
    )
    int reserve(@Param("id") Long id, @Param("eventId") Long eventId, @Param("q") int quantity);

    @Modifying
    @Query(
        "update TicketTier t set t.availableSeats=case when t.availableSeats + :q > t.quota then t.quota else t.availableSeats + :q end where t.id=:id and t.event.id=:eventId"
    )
    int release(@Param("id") Long id, @Param("eventId") Long eventId, @Param("q") int quantity);
}
