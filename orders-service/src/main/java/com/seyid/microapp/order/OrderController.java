package com.seyid.microapp.order;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService service;
    public OrderController(OrderService service){ this.service = service; }

    public record CreateOrderReq(Long productId, Long customerId, Integer quantity) {}

    @PostMapping
    public Order create(@RequestBody CreateOrderReq req){
        return service.create(req.productId(), req.customerId(), req.quantity());
    }

    @GetMapping
    public List<Order> all(){ return service.findAll(); }
}
