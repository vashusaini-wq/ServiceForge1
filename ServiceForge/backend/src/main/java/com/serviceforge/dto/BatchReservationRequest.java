package com.serviceforge.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public class BatchReservationRequest {

    @NotEmpty
    @Size(max = 20)
    @Valid
    private List<BatchReservationLineRequest> lines;

    public List<BatchReservationLineRequest> getLines() {
        return lines;
    }

    public void setLines(List<BatchReservationLineRequest> lines) {
        this.lines = lines;
    }
}
