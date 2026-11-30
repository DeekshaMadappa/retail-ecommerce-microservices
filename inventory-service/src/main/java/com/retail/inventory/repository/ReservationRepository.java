package com.retail.inventory.repository;

import com.retail.inventory.dto.ReservationResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class ReservationRepository {
    private final JdbcTemplate jdbc;

    public ReservationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public int insert(UUID id, long productId, int quantity) {
        return jdbc.update("""
            INSERT INTO inventory_reservation(reservation_id, product_id, quantity)
            VALUES (?, ?, ?) ON CONFLICT (reservation_id) DO NOTHING
            """, id, productId, quantity);
    }

    public Optional<ReservationResponse> findForUpdate(UUID id) {
        return jdbc.query("""
            SELECT reservation_id, product_id, quantity, released
            FROM inventory_reservation WHERE reservation_id = ? FOR UPDATE
            """, (rs, row) -> new ReservationResponse(rs.getObject("reservation_id", UUID.class),
                rs.getLong("product_id"), rs.getInt("quantity"), rs.getBoolean("released")), id)
            .stream().findFirst();
    }

    public void release(ReservationResponse reservation) {
        jdbc.update("UPDATE inventory SET quantity = quantity + ? WHERE product_id = ?",
            reservation.quantity(), reservation.productId());
        jdbc.update("UPDATE inventory_reservation SET released = TRUE WHERE reservation_id = ?",
            reservation.reservationId());
    }
}
