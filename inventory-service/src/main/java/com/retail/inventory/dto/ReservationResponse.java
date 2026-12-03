package com.retail.inventory.dto;

import java.util.UUID;

public record ReservationResponse(UUID reservationId, long productId, int quantity, boolean released) {}
