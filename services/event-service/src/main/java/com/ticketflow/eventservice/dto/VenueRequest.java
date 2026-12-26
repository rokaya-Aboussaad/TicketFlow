package com.ticketflow.eventservice.dto;

import jakarta.validation.constraints.*;

public record VenueRequest(
    @NotBlank String name,
    @NotBlank String address,
    @NotBlank String city,
    @NotNull @Min(1) Integer capacity
) {}
