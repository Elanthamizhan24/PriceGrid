package com.pricegrid.service;

import com.pricegrid.exception.PriceCellNotFoundException;
import com.pricegrid.model.PriceGridResponse;
import com.pricegrid.model.PriceRow;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PriceGridService {

    private static final List<Integer> WIDTHS = List.of(
            24, 30, 36, 48, 60, 72, 84, 96, 108, 120, 132, 144, 156, 168, 174
    );
    private static final List<Integer> HEIGHTS = List.of(36, 48, 60, 72, 84, 96, 108, 120, 132, 144);
    private static final int[][] REFERENCE_PRICES = {
            {239, 269, 307, 377, 450, 517, 594, 664, 735, 810, 877, 946, 1017, 1121, 1143},
            {272, 312, 357, 447, 536, 621, 711, 868, 883, 1055, 1060, 1230, 1236, 1365, 1393},
            {310, 359, 415, 514, 621, 732, 840, 1030, 1055, 1260, 1266, 1471, 1478, 1632, 1666},
            {344, 406, 467, 584, 701, 846, 967, 1184, 1216, 1451, 1461, 1695, 1703, 1886, 1923},
            {381, 450, 516, 662, 795, 954, 1095, 1347, 1388, 1660, 1669, 1948, 1956, 2169, 2212},
            {418, 496, 577, 735, 892, 1064, 1227, 1513, 1553, 1867, 1888, 2197, 2211, 2449, 2499},
            {455, 542, 626, 809, 987, 1163, 1344, 1658, 1704, 2049, 2070, 2413, 2428, 2694, 2748},
            {492, 586, 683, 887, 1083, 1276, 1484, 1830, 1876, 2277, 2288, 2673, 2683, 2981, 3041},
            {530, 674, 794, 1035, 1268, 1509, 1745, 1997, 2210, 2486, 2692, 2963, 3167, 3504, 3521},
            {562, 675, 795, 1038, 1272, 1513, 1750, 2162, 2218, 2686, 2701, 3161, 3177, 3520, 3526}
    };

    private final Map<Integer, Map<Integer, Integer>> pricesByHeight = new LinkedHashMap<>();
    private Instant updatedAt = Instant.now();

    public PriceGridService() {
        validateReferenceData();

        for (int rowIndex = 0; rowIndex < HEIGHTS.size(); rowIndex++) {
            Map<Integer, Integer> row = new LinkedHashMap<>();
            for (int columnIndex = 0; columnIndex < WIDTHS.size(); columnIndex++) {
                row.put(WIDTHS.get(columnIndex), REFERENCE_PRICES[rowIndex][columnIndex]);
            }
            pricesByHeight.put(HEIGHTS.get(rowIndex), row);
        }
    }

    public synchronized PriceGridResponse getGrid() {
        List<PriceRow> rows = HEIGHTS.stream()
                .map(height -> new PriceRow(height, WIDTHS.stream()
                        .map(width -> pricesByHeight.get(height).get(width))
                        .toList()))
                .toList();

        return new PriceGridResponse(WIDTHS, HEIGHTS, rows, updatedAt);
    }

    public synchronized PriceGridResponse updatePrice(int height, int width, int price) {
        validateCell(height, width);
        pricesByHeight.get(height).put(width, price);
        updatedAt = Instant.now();
        return getGrid();
    }

    private void validateCell(int height, int width) {
        if (!pricesByHeight.containsKey(height) || !WIDTHS.contains(width)) {
            throw new PriceCellNotFoundException(height, width);
        }
    }

    private void validateReferenceData() {
        if (REFERENCE_PRICES.length != HEIGHTS.size()) {
            throw new IllegalStateException("Reference price row count must match height count");
        }

        for (int[] row : REFERENCE_PRICES) {
            if (row.length != WIDTHS.size()) {
                throw new IllegalStateException("Reference price column count must match width count");
            }
        }
    }
}
