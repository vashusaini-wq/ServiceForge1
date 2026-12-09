package com.serviceforge.controller;

import com.serviceforge.dto.ApiError;
import com.serviceforge.dto.BatchReservationRequest;
import com.serviceforge.dto.BatchReservationResponse;
import com.serviceforge.dto.CreateReservationRequest;
import com.serviceforge.dto.ReservationSummary;
import com.serviceforge.model.Reservation;
import com.serviceforge.service.PartsReservationService;
import com.serviceforge.service.ReservationCriticUnavailableException;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.serviceforge.service.ResourceNotFoundException;
import com.serviceforge.service.InsufficientStockException;
import com.serviceforge.service.InvalidReservationRequestException;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ReservationController {

    private final PartsReservationService partsReservationService;

    public ReservationController(PartsReservationService partsReservationService) {
        this.partsReservationService = partsReservationService;
    }

    @GetMapping("/jobs/{jobId}/reservations")
    public ResponseEntity<?> getReservationsForJob(@PathVariable Long jobId) {
        try {
            List<ReservationSummary> reservations =
                    partsReservationService.getReservationsForJob(jobId);
            return ResponseEntity.ok(reservations);
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.status(404).body(new ApiError(exception.getMessage()));
        }
    }

    @PostMapping("/jobs/{jobId}/reservations")
    public ResponseEntity<?> reserve(
            @PathVariable Long jobId,
            @Valid @RequestBody CreateReservationRequest request) {
        try {
            Reservation reservation = partsReservationService.reserve(
                    jobId,
                    request.getPartId(),
                    request.getQuantity().intValueExact(),
                    request.getRequestId());
            return ResponseEntity.status(201).body(reservation);
        } catch (ResourceNotFoundException exception) {
            return ResponseEntity.status(404).body(new ApiError(exception.getMessage()));
        } catch (InvalidReservationRequestException exception) {
            return ResponseEntity.badRequest().body(new ApiError(exception.getMessage()));
        } catch (InsufficientStockException exception) {
            return ResponseEntity.status(409).body(new ApiError(exception.getMessage()));
        } catch (IllegalStateException exception) {
            return ResponseEntity.status(409).body(new ApiError(exception.getMessage()));
        } catch (ReservationCriticUnavailableException exception) {
            return ResponseEntity.status(503).body(new ApiError(exception.getMessage()));
        }
    }

    @GetMapping("/jobs/{jobId}/parts/{partId}/availability")
    public ResponseEntity<?> getAvailability(
            @PathVariable Long jobId,
            @PathVariable String partId) {
        return ResponseEntity.ok(partsReservationService.getAvailability(jobId, partId));
    }

    @PostMapping("/jobs/{jobId}/reservations/batch")
    public ResponseEntity<BatchReservationResponse> reserveBatch(
            @PathVariable Long jobId,
            @Valid @RequestBody BatchReservationRequest request) {
        return ResponseEntity.ok(partsReservationService.reserveBatch(jobId, request.getLines()));
    }
}
