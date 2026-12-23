package com.seyid.microapp.product;

import com.seyid.microapp.product.StockController.StockItem;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;

@Service
public class StockService {
    private final ProductRepository repo;
    public StockService(ProductRepository repo){ this.repo = repo; }

    /** Tout ou rien : si un seul produit manque, la transaction annule toutes les réservations. */
    @Transactional
    public List<Product> reserve(List<StockItem> items){
        for (StockItem item : ordered(items)) {
            if (repo.decreaseStock(item.productId(), item.quantity()) == 0) {
                Product p = repo.findById(item.productId()).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Produit introuvable : " + item.productId()));
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Stock insuffisant pour " + p.getName() + " (disponible : " + p.getStock() + ")");
            }
        }
        return repo.findAllById(items.stream().map(StockItem::productId).toList());
    }

    /** Un produit supprimé depuis la commande est simplement ignoré. */
    @Transactional
    public void release(List<StockItem> items){
        for (StockItem item : ordered(items)) repo.increaseStock(item.productId(), item.quantity());
    }

    /** Toujours verrouiller les lignes dans le même ordre évite les interblocages. */
    private List<StockItem> ordered(List<StockItem> items){
        return items.stream().sorted(Comparator.comparing(StockItem::productId)).toList();
    }
}
