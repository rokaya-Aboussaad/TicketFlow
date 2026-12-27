package com.ticketflow.bookingservice.dto;

import jakarta.validation.constraints.*;

public record CreateBookingRequest(
    Long customerId, // ignoré : déduit du jeton
    @NotNull @Positive Long eventId,
    @NotNull @Min(1) @Max(10) Integer quantity,
    @Positive Long tierId
) {}
