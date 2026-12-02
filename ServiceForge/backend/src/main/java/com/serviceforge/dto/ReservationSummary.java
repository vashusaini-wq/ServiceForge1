package com.serviceforge.dto;

import com.serviceforge.model.ReservationStatus;

public record ReservationSummary(Long jobId, String partId, int quantity, ReservationStatus status) {
}
