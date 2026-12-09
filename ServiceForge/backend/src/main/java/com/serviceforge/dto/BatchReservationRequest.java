package com.serviceforge.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class BatchReservationRequest {

    @NotEmpty
    @Valid
    private List<BatchReservationLineRequest> lines;

    public List<BatchReservationLineRequest> getLines() {
        return lines;
    }

    public void setLines(List<BatchReservationLineRequest> lines) {
        this.lines = lines;
    }
}
