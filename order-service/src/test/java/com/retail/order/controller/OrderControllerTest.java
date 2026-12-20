package com.retail.order.controller;

import com.retail.order.dto.OrderRequest;
import com.retail.order.dto.OrderResponse;
import com.retail.order.entity.OrderStatus;
import com.retail.order.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OrderController.class)
class OrderControllerTest {
    private static final UUID ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
    @Autowired MockMvc mvc;
    @MockitoBean OrderService orders;

    @Test
    void createsPendingOrder() throws Exception {
        when(orders.create(new OrderRequest(42, 3)))
            .thenReturn(new OrderResponse(ID, 42, 3, OrderStatus.PENDING));
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":42,\"quantity\":3}"))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", "/api/orders/" + ID))
            .andExpect(jsonPath("$.status").value("PENDING"))
            .andExpect(jsonPath("$.id").value(ID.toString()));
    }

    @Test
    void rejectsInvalidQuantity() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":42,\"quantity\":0}"))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(orders);
    }

    @Test
    void rejectsMissingProductId() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantity\":3}"))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(orders);
    }

    @Test
    void rejectsMissingQuantity() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":42}"))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(orders);
    }

    @Test
    void rejectsMalformedOrderId() throws Exception {
        mvc.perform(get("/api/orders/not-a-uuid"))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(orders);
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":42,"))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(orders);
    }

    @Test
    void rejectsUnsupportedContentType() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.TEXT_PLAIN)
                .content("productId=42&quantity=3"))
            .andExpect(status().isUnsupportedMediaType());
        verifyNoInteractions(orders);
    }

    @Test
    void retrievesOrder() throws Exception {
        when(orders.get(ID)).thenReturn(new OrderResponse(ID, 42, 3, OrderStatus.PENDING));
        mvc.perform(get("/api/orders/{id}", ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.productId").value(42))
            .andExpect(jsonPath("$.quantity").value(3));
    }

    @Test
    void returnsNotFoundForMissingOrder() throws Exception {
        when(orders.get(ID)).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));
        mvc.perform(get("/api/orders/{id}", ID)).andExpect(status().isNotFound());
    }
}
