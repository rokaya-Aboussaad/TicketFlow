package com.ticketflow.eventservice.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record TierRequest(
    @NotBlank String name,
    @NotNull @DecimalMin("0.0") BigDecimal price,
    @NotNull @Min(1) Integer quota
) {}
