package com.seyid.microapp.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductRepository repo;
    public ProductController(ProductRepository repo){ this.repo = repo; }

    /** Le stock vaut 0 s'il n'est pas précisé. */
    public record ProductReq(
            @NotBlank(message = "Le nom est obligatoire") String name,
            String category,
            @NotNull(message = "Le prix est obligatoire") @Positive(message = "Le prix doit être positif") BigDecimal price,
            @PositiveOrZero(message = "Le stock ne peut pas être négatif") Integer stock) {}

    @GetMapping
    public List<Product> all(@RequestParam(required = false) String q,
                             @RequestParam(required = false) String category){
        return repo.search(q, category);
    }

    @GetMapping("/{id}")
    public Product get(@PathVariable Long id){
        return repo.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produit introuvable : " + id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Product create(@Valid @RequestBody ProductReq req){ return save(new Product(), req); }

    @PutMapping("/{id}")
    public Product update(@PathVariable Long id, @Valid @RequestBody ProductReq req){ return save(get(id), req); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id){ repo.delete(get(id)); }

    private Product save(Product p, ProductReq req){
        p.setName(req.name());
        p.setCategory(req.category());
        p.setPrice(req.price());
        p.setStock(req.stock() == null ? 0 : req.stock());
        return repo.save(p);
    }
}
