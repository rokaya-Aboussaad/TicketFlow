package com.ticketflow.eventservice.dto;

import com.ticketflow.eventservice.domain.Event;
import java.util.List;
import org.springframework.data.domain.Page;

public record EventPage(List<Event> content, int page, int size, long totalElements, int totalPages) {

    public static EventPage from(Page<Event> p) {
        return new EventPage(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }
}
