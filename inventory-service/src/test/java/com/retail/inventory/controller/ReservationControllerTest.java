package com.retail.inventory.controller;

import com.retail.inventory.dto.ReservationResponse;
import com.retail.inventory.service.ReservationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ReservationController.class)
class ReservationControllerTest {
    private static final UUID ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");

    @Autowired
    MockMvc mvc;

    @MockitoBean
    ReservationService service;

    @Test
    void returnsReservationDetails() throws Exception {
        when(service.reserve(ID, 1L, 2))
            .thenReturn(new ReservationResponse(ID, 1L, 2, false));

        mvc.perform(put("/api/inventory/1/reservations/{id}", ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantity\":2}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.reservationId").value(ID.toString()))
            .andExpect(jsonPath("$.productId").value(1))
            .andExpect(jsonPath("$.quantity").value(2))
            .andExpect(jsonPath("$.released").value(false));

        verify(service).reserve(ID, 1L, 2);
    }

    @Test
    void rejectsZeroQuantity() throws Exception {
        mvc.perform(put("/api/inventory/1/reservations/{id}", ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantity\":0}"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void rejectsInvalidReservationId() throws Exception {
        mvc.perform(put("/api/inventory/1/reservations/not-a-uuid")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantity\":2}"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void returnsConflictWhenReservationFails() throws Exception {
        when(service.reserve(ID, 1L, 2))
            .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient stock"));

        mvc.perform(put("/api/inventory/1/reservations/{id}", ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantity\":2}"))
            .andExpect(status().isConflict());
    }

    @Test
    void returnsReleasedReservation() throws Exception {
        when(service.release(ID))
            .thenReturn(new ReservationResponse(ID, 1L, 2, true));

        mvc.perform(put("/api/inventory/reservations/{id}/release", ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.reservationId").value(ID.toString()))
            .andExpect(jsonPath("$.released").value(true));

        verify(service).release(ID);
    }
}
