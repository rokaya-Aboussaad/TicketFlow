package com.ticketflow.notificationservice.repo;

import com.ticketflow.notificationservice.domain.NotificationRequest;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<NotificationRequest, Long> {
    boolean existsByEventKey(String eventKey);

    List<NotificationRequest> findByStatusIn(Collection<String> statuses);

    List<NotificationRequest> findByBookingId(Long bookingId);
}
