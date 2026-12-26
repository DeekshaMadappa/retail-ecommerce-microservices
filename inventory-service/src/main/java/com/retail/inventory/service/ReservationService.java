package com.retail.inventory.service;

import com.retail.inventory.dto.ReservationResponse;
import com.retail.inventory.repository.ReservationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class ReservationService {
    private final ReservationRepository reservations;
    private final InventoryService inventory;

    public ReservationService(ReservationRepository reservations, InventoryService inventory) {
        this.reservations = reservations;
        this.inventory = inventory;
    }

    @Transactional
    public ReservationResponse reserve(UUID id, long productId, int quantity) {
        if (productId <= 0 || quantity <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid reservation");
        }
        inventory.get(productId);
        int inserted = reservations.insert(id, productId, quantity);
        var reservation = find(id);
        if (reservation.productId() != productId || reservation.quantity() != quantity) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Reservation ID already used");
        }
        if (inserted == 1) {
            inventory.reserve(productId, quantity);
        }
        return reservation;
    }

    @Transactional
    public ReservationResponse release(UUID id) {
        var reservation = find(id);
        if (!reservation.released()) {
            reservations.release(reservation);
        }
        return new ReservationResponse(id, reservation.productId(), reservation.quantity(), true);
    }

    private ReservationResponse find(UUID id) {
        return reservations.findForUpdate(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found"));
    }
}
