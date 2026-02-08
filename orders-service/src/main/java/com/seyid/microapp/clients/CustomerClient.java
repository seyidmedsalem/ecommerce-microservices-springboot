package com.seyid.microapp.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "customers-service", path = "/api/customers")
public interface CustomerClient {
    @GetMapping("/{id}")
    CustomerDto getCustomer(@PathVariable("id") Long id);

    record CustomerDto(Long id, String name, String email) {}
}
