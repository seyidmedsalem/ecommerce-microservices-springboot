package com.seyid.microapp.order;

import com.seyid.microapp.clients.CustomerClient;
import com.seyid.microapp.clients.ProductClient;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class OrderService {
    private final OrderRepository repo;
    private final ProductClient productClient;
    private final CustomerClient customerClient;

    public OrderService(OrderRepository repo, ProductClient productClient, CustomerClient customerClient) {
        this.repo = repo; this.productClient = productClient; this.customerClient = customerClient;
    }

    public Order create(Long productId, Long customerId, Integer qty){
        var product = productClient.getProduct(productId);
        var customer = customerClient.getCustomer(customerId);
        var total = product.price().multiply(BigDecimal.valueOf(qty));
        var order = new Order();
        order.setProductId(productId);
        order.setCustomerId(customerId);
        order.setQuantity(qty);
        order.setTotal(total);
        return repo.save(order);
    }

    public List<Order> findAll(){
        return repo.findAll();
    }
}
