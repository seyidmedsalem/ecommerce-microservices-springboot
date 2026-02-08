package com.seyid.microapp.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.math.BigDecimal;

@FeignClient(name = "products-service", path = "/api/products")
public interface ProductClient {
    @GetMapping("/{id}")
    ProductDto getProduct(@PathVariable("id") Long id);

    record ProductDto(Long id, String name, BigDecimal price) {}
}
