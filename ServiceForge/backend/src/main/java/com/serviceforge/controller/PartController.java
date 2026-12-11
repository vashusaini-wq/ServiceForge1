package com.serviceforge.controller;

import com.serviceforge.dto.ApiError;
import com.serviceforge.dto.PartAvailability;
import com.serviceforge.service.PartsReservationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/parts")
public class PartController {

    private final PartsReservationService partsReservationService;

    public PartController(PartsReservationService partsReservationService) {
        this.partsReservationService = partsReservationService;
    }

    @GetMapping
    public ResponseEntity<List<PartAvailability>> getAllParts() {
        return ResponseEntity.ok(partsReservationService.getAllAvailability());
    }

    @GetMapping("/{partId}/availability")
    public ResponseEntity<?> getAvailability(@PathVariable String partId) {
        try {
            return ResponseEntity.ok(partsReservationService.getAvailability(partId));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.status(404).body(new ApiError(exception.getMessage()));
        }
    }
}
