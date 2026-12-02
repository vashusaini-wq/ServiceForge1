package com.serviceforge.service;

public class ReservationCriticUnavailableException extends RuntimeException {

    public ReservationCriticUnavailableException(Throwable cause) {
        super("Reservation critic is unavailable; reservation was not finalized", cause);
    }
}
