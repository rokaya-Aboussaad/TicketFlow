package com.ticketflow.eventservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;

public record EventFilter(
    String q,
    String venue,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
    BigDecimal minPrice,
    BigDecimal maxPrice,
    String city,
    Long categoryId
) {}
