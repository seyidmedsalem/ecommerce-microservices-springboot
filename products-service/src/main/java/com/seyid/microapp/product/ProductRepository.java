package com.seyid.microapp.product;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @Query("""
            select p from Product p
            where (:q is null or lower(p.name) like lower(concat('%', cast(:q as string), '%')))
              and (:category is null or lower(p.category) = lower(cast(:category as string)))
            order by p.id""")
    List<Product> search(String q, String category);

    /** Décrément atomique : renvoie 0 si le stock est insuffisant, même en cas d'achats simultanés. */
    @Modifying(clearAutomatically = true)
    @Query("update Product p set p.stock = p.stock - :quantity where p.id = :id and p.stock >= :quantity")
    int decreaseStock(Long id, int quantity);

    @Modifying(clearAutomatically = true)
    @Query("update Product p set p.stock = p.stock + :quantity where p.id = :id")
    int increaseStock(Long id, int quantity);
}
