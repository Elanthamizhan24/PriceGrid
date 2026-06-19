package com.pricegrid.model;

import java.time.Instant;
import java.util.List;

public record PriceGridResponse(
        List<Integer> widths,
        List<Integer> heights,
        List<PriceRow> prices,
        Instant updatedAt
) {
}
