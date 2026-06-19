package com.pricegrid.model;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record PriceUpdateRequest(
        @NotNull(message = "is required")
        @Min(value = 1, message = "must be greater than zero")
        Integer height,

        @NotNull(message = "is required")
        @Min(value = 1, message = "must be greater than zero")
        Integer width,

        @NotNull(message = "is required")
        @Min(value = 0, message = "must be zero or greater")
        Integer price
) {
}
