package com.retail.product.controller;

import com.retail.product.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
class ProductControllerTest {
    @Autowired
    MockMvc mvc;

    @MockitoBean
    ProductService service;

    @Test
    void rejectsInvalidProductBeforeCallingService() throws Exception {
        mvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"sku":"","name":"Shirt","price":0}
                    """))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void rejectsInvalidPageSize() throws Exception {
        mvc.perform(get("/api/products").param("size", "101"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void rejectsNegativePage() throws Exception {
        mvc.perform(get("/api/products").param("page", "-1"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void duplicateSkuReturnsConflict() throws Exception {
        when(service.create(any())).thenThrow(new DataIntegrityViolationException("duplicate SKU"));

        mvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"sku":"A1","name":"Shirt","price":19.99}
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));
    }
}
