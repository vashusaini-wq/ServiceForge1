package com.serviceforge.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public class BatchReservationResponse {

    private final List<ReservationLineResult> lines;

    @JsonCreator
    public BatchReservationResponse(@JsonProperty("lines") List<ReservationLineResult> lines) {
        this.lines = List.copyOf(lines);
    }

    public List<ReservationLineResult> getLines() {
        return lines;
    }
}
