package com.seyid.microapp.order;

import com.seyid.microapp.clients.CustomerClient;
import com.seyid.microapp.clients.ProductClient;
import com.seyid.microapp.clients.ProductClient.*;
import feign.FeignException;
import feign.Request;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class OrderApiTest {
    @Autowired MockMvc mvc;
    @Autowired OrderRepository repo;
    @MockBean ProductClient products;
    @MockBean CustomerClient customers;

    private static final String ORDER = """
            {"customerId":1,"items":[{"productId":1,"quantity":2},{"productId":2,"quantity":1},{"productId":1,"quantity":1}]}""";
    private static final StockReq STOCK = new StockReq(List.of(new StockItem(1L, 3), new StockItem(2L, 1)));

    private void catalogue() {
        when(products.reserve(any())).thenReturn(List.of(
                new ProductDto(1L, "Laptop", new BigDecimal("1200")), new ProductDto(2L, "Phone", new BigDecimal("600.50"))));
    }
    private ResultActions create(String json) throws Exception {
        return mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(json));
    }
    private ResultActions moveTo(long id, String s) throws Exception {
        return mvc.perform(patch("/api/orders/" + id + "/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"" + s + "\"}"));
    }
    private long existing() {
        return repo.save(new Order(1L, List.of(new OrderLine(1L, "Laptop", BigDecimal.TEN, 3),
                new OrderLine(2L, "Phone", BigDecimal.ONE, 1)))).getId();
    }
    private static Request request() {
        return Request.create(Request.HttpMethod.GET, "/", Map.of(), null, null, null);
    }

    @Test
    void cree_une_commande_et_regroupe_les_doublons() throws Exception {
        catalogue();
        create(ORDER).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.lines.length()").value(2))
                .andExpect(jsonPath("$.total").value(4200.50));
        verify(products).reserve(STOCK);
    }

    @Test
    void erreurs_distantes_traduites_et_rien_enregistre() throws Exception {
        long before = repo.count();
        when(customers.getCustomer(1L)).thenThrow(new FeignException.NotFound("", request(), null, Map.of()));
        create(ORDER).andExpect(status().isBadRequest());
        verify(products, never()).reserve(any());

        reset(customers);
        when(products.reserve(any())).thenThrow(new FeignException.Conflict("", request(), null, Map.of()));
        create(ORDER).andExpect(status().isConflict());

        reset(products);
        when(products.reserve(any())).thenThrow(new RuntimeException("down"));
        create(ORDER).andExpect(status().isServiceUnavailable());
        assertThat(repo.count()).isEqualTo(before);
    }

    @Test
    void refuse_une_commande_vide() throws Exception {
        create("{\"customerId\":1,\"items\":[]}").andExpect(status().isBadRequest());
    }

    @Test
    void rend_le_stock_si_l_enregistrement_echoue() {
        catalogue();
        OrderRepository broken = mock(OrderRepository.class);
        when(broken.save(any())).thenThrow(new IllegalStateException("db"));
        OrderService service = new OrderService(broken, products, customers);
        assertThatThrownBy(() -> service.create(1L, List.of(
                new OrderController.ItemReq(1L, 3), new OrderController.ItemReq(2L, 1)))).hasMessage("db");
        verify(products).release(STOCK);
    }

    @Test
    void annulation_rend_le_stock_une_seule_fois() throws Exception {
        long id = existing();
        moveTo(id, "CANCELLED").andExpect(status().isOk());
        moveTo(id, "CANCELLED").andExpect(status().isConflict());
        verify(products, times(1)).release(STOCK);
    }

    @Test
    void annulation_impossible_apres_expedition() throws Exception {
        long id = existing();
        moveTo(id, "SHIPPED").andExpect(status().isConflict());
        moveTo(id, "PAID").andExpect(status().isOk());
        moveTo(id, "SHIPPED").andExpect(status().isOk());
        moveTo(id, "CANCELLED").andExpect(status().isConflict());
        verify(products, never()).release(any());
    }

    @Test
    void annulation_non_enregistree_si_le_stock_est_injoignable() throws Exception {
        long id = existing();
        doThrow(new RuntimeException("down")).when(products).release(any());
        moveTo(id, "CANCELLED").andExpect(status().isServiceUnavailable());
        assertThat(repo.findById(id).orElseThrow().getStatus()).isEqualTo(OrderStatus.CREATED);
    }
}
