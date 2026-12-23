package com.seyid.microapp.order;

import com.seyid.microapp.clients.CustomerClient;
import com.seyid.microapp.clients.ProductClient;
import com.seyid.microapp.clients.ProductClient.ProductDto;
import com.seyid.microapp.clients.ProductClient.StockItem;
import com.seyid.microapp.clients.ProductClient.StockReq;
import com.seyid.microapp.order.OrderController.ItemReq;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Service
public class OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository repo;
    private final ProductClient productClient;
    private final CustomerClient customerClient;

    public OrderService(OrderRepository repo, ProductClient productClient, CustomerClient customerClient) {
        this.repo = repo; this.productClient = productClient; this.customerClient = customerClient;
    }

    /** Vérifie le client, réserve le stock, puis enregistre ; le stock est rendu si l'enregistrement échoue. */
    public Order create(Long customerId, List<ItemReq> items){
        // Un même produit demandé deux fois devient une seule ligne
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (ItemReq i : items) quantities.merge(i.productId(), i.quantity(), Math::addExact);

        call(() -> customerClient.getCustomer(customerId), "Client introuvable : " + customerId);
        StockReq stock = new StockReq(quantities.entrySet().stream()
                .map(e -> new StockItem(e.getKey(), e.getValue())).toList());
        List<ProductDto> products = call(() -> productClient.reserve(stock), "Un des produits est introuvable");

        try {
            Map<Long, ProductDto> byId = products.stream()
                    .collect(Collectors.toMap(ProductDto::id, Function.identity()));
            List<OrderLine> lines = quantities.entrySet().stream().map(e -> {
                ProductDto p = byId.get(e.getKey());
                return new OrderLine(p.id(), p.name(), p.price(), e.getValue());
            }).toList();
            return repo.save(new Order(customerId, lines));
        } catch (RuntimeException ex) {
            try {
                productClient.release(stock);
            } catch (RuntimeException releaseError) {
                log.error("Stock non restitué, à corriger manuellement : {}", stock, releaseError);
            }
            throw ex;
        }
    }

    public List<Order> search(Long customerId, OrderStatus status){ return repo.search(customerId, status); }

    public Order get(Long id){
        return repo.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Commande introuvable : " + id));
    }

    @Transactional
    public Order changeStatus(Long id, OrderStatus next){
        Order order = get(id);
        if (!order.getStatus().canMoveTo(next)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Transition impossible : " + order.getStatus() + " → " + next);
        }
        order.setStatus(next);
        // Écrit avant l'appel distant : une annulation concurrente échoue ici, sans rendre le stock deux fois
        repo.saveAndFlush(order);
        if (next == OrderStatus.CANCELLED) {
            StockReq stock = new StockReq(order.getLines().stream()
                    .map(l -> new StockItem(l.getProductId(), l.getQuantity())).toList());
            call(() -> { productClient.release(stock); return null; }, "Stock introuvable");
        }
        return order;
    }

    /** Traduit les erreurs distantes : 404 → 400 (référence invalide), 409 → 409 (stock), le reste → 503. */
    private <T> T call(Supplier<T> remote, String notFoundMessage){
        try {
            return remote.get();
        } catch (FeignException.NotFound ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, notFoundMessage);
        } catch (FeignException.Conflict ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Stock insuffisant pour cette commande");
        } catch (RuntimeException ex) {
            log.warn("Appel distant en échec : {}", ex.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service distant injoignable, réessayez plus tard");
        }
    }
}
