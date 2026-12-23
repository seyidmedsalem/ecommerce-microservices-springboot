package com.seyid.microapp.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService service;
    public OrderController(OrderService service){ this.service = service; }

    public record ItemReq(@NotNull Long productId, @NotNull @Positive Integer quantity) {}
    public record CreateOrderReq(@NotNull Long customerId, @NotEmpty @Valid List<ItemReq> items) {}
    public record StatusReq(@NotNull OrderStatus status) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Order create(@Valid @RequestBody CreateOrderReq req){
        return service.create(req.customerId(), req.items());
    }

    @GetMapping
    public List<Order> all(@RequestParam(required = false) Long customerId,
                           @RequestParam(required = false) OrderStatus status){
        return service.search(customerId, status);
    }

    @GetMapping("/{id}")
    public Order get(@PathVariable Long id){ return service.get(id); }

    @PatchMapping("/{id}/status")
    public Order changeStatus(@PathVariable Long id, @Valid @RequestBody StatusReq req){
        return service.changeStatus(id, req.status());
    }
}
