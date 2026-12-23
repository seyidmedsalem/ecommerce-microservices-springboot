package com.seyid.microapp.product;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ProductApiTest {
    @Autowired MockMvc mvc;
    @Autowired ProductRepository repo;
    @Autowired StockService stockService;
    Product laptop, phone;

    @BeforeEach
    void setUp() {
        repo.deleteAll();
        laptop = repo.save(new Product("Laptop Pro", "Informatique", new BigDecimal("1200"), 5));
        phone = repo.save(new Product("Phone", "Téléphonie", new BigDecimal("600"), 1));
    }

    private ResultActions send(String path, String json) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String items(int laptops, int phones) {
        return """
                {"items":[{"productId":%d,"quantity":%d},{"productId":%d,"quantity":%d}]}"""
                .formatted(laptop.getId(), laptops, phone.getId(), phones);
    }

    private int stock(Product p) { return repo.findById(p.getId()).orElseThrow().getStock(); }

    @Test
    void recherche_par_nom_et_categorie() throws Exception {
        mvc.perform(get("/api/products").param("q", "PRO").param("category", "informatique"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Laptop Pro"));
        mvc.perform(get("/api/products")).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void produit_inconnu_404_et_produit_invalide_400() throws Exception {
        mvc.perform(get("/api/products/999999")).andExpect(status().isNotFound());
        send("/api/products", "{\"name\":\"\",\"price\":-1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.price").exists());
    }

    @Test
    void creation_sans_stock_reste_possible() throws Exception {
        send("/api/products", "{\"name\":\"Tablet\",\"price\":350}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.stock").value(0));
    }

    @Test
    void reservation_puis_restitution() throws Exception {
        send("/internal/stock/reserve", items(2, 1)).andExpect(status().isOk());
        assertThat(stock(laptop)).isEqualTo(3);
        assertThat(stock(phone)).isZero();
        send("/internal/stock/release", items(2, 1)).andExpect(status().isNoContent());
        assertThat(stock(laptop)).isEqualTo(5);
    }

    @Test
    void reservation_tout_ou_rien() throws Exception {
        send("/internal/stock/reserve", items(2, 9)).andExpect(status().isConflict());
        assertThat(stock(laptop)).isEqualTo(5);
    }

    @Test
    void pas_de_survente_avec_des_achats_simultanes() throws Exception {
        AtomicInteger ok = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(8);
        for (int i = 0; i < 20; i++) pool.submit(() -> {
            stockService.reserve(java.util.List.of(new StockController.StockItem(laptop.getId(), 1)));
            ok.incrementAndGet();
        });
        pool.shutdown();
        assertThat(pool.awaitTermination(20, TimeUnit.SECONDS)).isTrue();
        assertThat(ok.get()).isEqualTo(5);
        assertThat(stock(laptop)).isZero();
    }
}
