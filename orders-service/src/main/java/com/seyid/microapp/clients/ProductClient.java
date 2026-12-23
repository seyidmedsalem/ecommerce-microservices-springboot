package com.seyid.microapp.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.math.BigDecimal;
import java.util.List;

@FeignClient(name = "products-service", path = "/internal/stock")
public interface ProductClient {
    /** Réserve tout ou rien ; renvoie les produits avec leur prix actuel. */
    @PostMapping("/reserve")
    List<ProductDto> reserve(@RequestBody StockReq req);

    @PostMapping("/release")
    void release(@RequestBody StockReq req);

    record ProductDto(Long id, String name, BigDecimal price) {}
    record StockItem(Long productId, Integer quantity) {}
    record StockReq(List<StockItem> items) {}
}
