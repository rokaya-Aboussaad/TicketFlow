package com.ticketflow.bookingservice.repo;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.ticketflow.bookingservice.domain.Booking;
import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    Optional<Booking> findByIdempotencyKey(String key);
    List<Booking> findByCustomerId(Long customerId);
    List<Booking> findByStatusAndExpiresAtBefore(String status, Instant now);

    // Changement d'état seulement si la réservation est encore en attente
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Booking b set b.status=:status where b.id=:id and b.status='PENDING_PAYMENT'")
    int closePending(@Param("id") Long id, @Param("status") String status);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Booking b set b.status='CONFIRMED' where b.id=:id and b.status='PENDING_PAYMENT' and b.expiresAt>:now")
    int confirmPending(@Param("id") Long id, @Param("now") Instant now);
}
