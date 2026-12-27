package com.ticketflow.notificationservice.service;

import com.ticketflow.notificationservice.channel.NotificationChannel;
import com.ticketflow.notificationservice.domain.NotificationRequest;
import com.ticketflow.notificationservice.repo.NotificationRepository;
import java.util.List;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private final NotificationRepository repo;
    private final NotificationChannel channel;

    public NotificationService(NotificationRepository repo, NotificationChannel channel) {
        this.repo = repo;
        this.channel = channel;
    }

    public void notify(String eventKey, Long customerId, Long bookingId, String message) {
        if (repo.existsByEventKey(eventKey)) return;
        deliver(repo.save(new NotificationRequest(eventKey, customerId, bookingId, message, channel.name())));
    }

    @Scheduled(fixedDelay = 30000)
    public void retry() {
        repo.findByStatusIn(List.of("PENDING", "FAILED")).forEach(this::deliver);
    }

    // Un échec d'envoi n'affecte ni la réservation ni le paiement
    private void deliver(NotificationRequest request) {
        try {
            channel.send(request.getCustomerId(), request.getMessage());
            request.sent();
        } catch (RuntimeException ex) {
            request.failed(ex.getClass().getSimpleName());
        }
        repo.save(request);
    }
}
