package com.pricegrid.api;

import com.pricegrid.model.PriceGridResponse;
import com.pricegrid.model.PriceUpdateRequest;
import com.pricegrid.service.PriceGridService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/prices")
public class PriceGridController {

    private final PriceGridService priceGridService;

    public PriceGridController(PriceGridService priceGridService) {
        this.priceGridService = priceGridService;
    }

    @GetMapping
    public PriceGridResponse getPrices() {
        return priceGridService.getGrid();
    }

    @PostMapping
    public PriceGridResponse updatePrice(@Valid @RequestBody PriceUpdateRequest request) {
        return priceGridService.updatePrice(request.height(), request.width(), request.price());
    }
}
