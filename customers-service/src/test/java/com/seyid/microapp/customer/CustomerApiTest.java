package com.seyid.microapp.customer;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CustomerApiTest {
    @Autowired MockMvc mvc;

    private ResultActions create(String name, String email) throws Exception {
        return mvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"%s\",\"email\":\"%s\"}".formatted(name, email)));
    }

    @Test
    void refuse_un_email_invalide_ou_deja_utilise() throws Exception {
        create("Chloé", "pas-un-email").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());
        create("Chloé", "chloe@example.com").andExpect(status().isCreated());
        create("Autre", "chloe@example.com").andExpect(status().isConflict());
    }

    @Test
    void client_inconnu_404() throws Exception {
        mvc.perform(get("/api/customers/999999")).andExpect(status().isNotFound());
    }
}
