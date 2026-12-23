package com.seyid.microapp.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Réservé à orders-service : ces routes ne sont pas exposées par la gateway. */
@RestController
@RequestMapping("/internal/stock")
public class StockController {
    private final StockService service;
    public StockController(StockService service){ this.service = service; }

    public record StockItem(@NotNull Long productId, @NotNull @Positive Integer quantity) {}
    public record StockReq(@NotEmpty @Valid List<StockItem> items) {}

    @PostMapping("/reserve")
    public List<Product> reserve(@Valid @RequestBody StockReq req){ return service.reserve(req.items()); }

    @PostMapping("/release")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@Valid @RequestBody StockReq req){ service.release(req.items()); }
}
