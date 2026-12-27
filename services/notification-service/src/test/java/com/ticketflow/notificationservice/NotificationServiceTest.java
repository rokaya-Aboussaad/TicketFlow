package com.ticketflow.notificationservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ticketflow.notificationservice.channel.NotificationChannel;
import com.ticketflow.notificationservice.domain.NotificationRequest;
import com.ticketflow.notificationservice.repo.NotificationRepository;
import com.ticketflow.notificationservice.service.NotificationService;
import java.util.List;
import org.junit.jupiter.api.Test;

class NotificationServiceTest {

    private final NotificationRepository repo = mock(NotificationRepository.class);
    private final NotificationChannel channel = mock(NotificationChannel.class);
    private final NotificationService service = new NotificationService(repo, channel);

    @Test
    void ignoresDuplicate() {
        when(repo.existsByEventKey("k")).thenReturn(true);

        service.notify("k", 1L, 2L, "message");

        verify(channel, never()).send(any(), any());
    }

    @Test
    void failureIsRecordedThenRetried() {
        var request = new NotificationRequest("k", 1L, 2L, "message", "TEST");
        when(repo.findByStatusIn(any())).thenReturn(List.of(request));
        doThrow(new IllegalStateException()).doNothing().when(channel).send(1L, "message");

        service.retry();
        assertEquals("FAILED", request.getStatus());

        service.retry();
        assertEquals("SENT", request.getStatus());
        assertEquals(2, request.getAttempts());
    }
}
