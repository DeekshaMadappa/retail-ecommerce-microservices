package com.retail.inventory.controller;

import com.retail.inventory.dto.ReservationResponse;
import com.retail.inventory.dto.ReserveRequest;
import com.retail.inventory.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/inventory")
public class ReservationController {
    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    @PutMapping("/{productId}/reservations/{reservationId}")
    public ReservationResponse reserve(@PathVariable long productId, @PathVariable UUID reservationId,
                                       @Valid @RequestBody ReserveRequest request) {
        return service.reserve(reservationId, productId, request.quantity());
    }

    @PutMapping("/reservations/{reservationId}/release")
    public ReservationResponse release(@PathVariable UUID reservationId) {
        return service.release(reservationId);
    }
}
