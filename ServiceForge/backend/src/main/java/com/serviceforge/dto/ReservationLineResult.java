package com.serviceforge.dto;

import java.util.UUID;

public class ReservationLineResult {

    private final String partId;
    private final int requestedQuantity;
    private final int availableQuantity;
    private final int shortageQuantity;
    private final String outcome;
    private final UUID reservationId;

    public ReservationLineResult(
            String partId,
            int requestedQuantity,
            int availableQuantity,
            int shortageQuantity,
            String outcome,
            UUID reservationId) {
        this.partId = partId;
        this.requestedQuantity = requestedQuantity;
        this.availableQuantity = availableQuantity;
        this.shortageQuantity = shortageQuantity;
        this.outcome = outcome;
        this.reservationId = reservationId;
    }

    public String getPartId() {
        return partId;
    }

    public int getRequestedQuantity() {
        return requestedQuantity;
    }

    public int getAvailableQuantity() {
        return availableQuantity;
    }

    public int getShortageQuantity() {
        return shortageQuantity;
    }

    public String getOutcome() {
        return outcome;
    }

    public UUID getReservationId() {
        return reservationId;
    }
}
