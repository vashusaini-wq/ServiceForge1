package com.serviceforge.service;

import com.serviceforge.data.JobRepository;
import com.serviceforge.data.PartRepository;
import com.serviceforge.data.ReservationRepository;
import com.serviceforge.dto.PartAvailability;
import com.serviceforge.dto.ReservationSummary;
import com.serviceforge.model.Job;
import com.serviceforge.model.JobStatus;
import com.serviceforge.model.Part;
import com.serviceforge.model.Reservation;
import com.serviceforge.model.ReservationStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class PartsReservationService {

    private final JobRepository jobs;
    private final PartRepository parts;
    private final ReservationRepository reservations;
    private final ReservationCritic reservationCritic;

    public PartsReservationService(
            JobRepository jobs,
            PartRepository parts,
            ReservationRepository reservations,
            ReservationCritic reservationCritic) {
        this.jobs = jobs;
        this.parts = parts;
        this.reservations = reservations;
        this.reservationCritic = reservationCritic;
    }

    @Transactional(readOnly = true)
    public List<PartAvailability> getAllAvailability() {
        return parts.findAll().stream().map(this::toAvailability).toList();
    }

    @Transactional(readOnly = true)
    public PartAvailability getAvailability(String partId) {
        Part part = parts.findById(partId)
                .orElseThrow(() -> new IllegalArgumentException("No part with id " + partId));
        return toAvailability(part);
    }

    @Transactional(readOnly = true)
    public List<ReservationSummary> getReservationsForJob(Long jobId) {
        if (!jobs.existsById(jobId)) {
            throw new IllegalArgumentException("No job with id " + jobId);
        }
        return reservations.findByJobId(jobId).stream()
                .map(reservation -> new ReservationSummary(
                        reservation.getJobId(),
                        reservation.getPartId(),
                        reservation.getQuantity(),
                        reservation.getStatus()))
                .toList();
    }

    @Transactional
    public Reservation reserve(Long jobId, String partId, int quantity, String userId, String requestId) {
        Reservation existingRequest = reservations.findByRequestId(requestId).orElse(null);
        if (existingRequest != null) {
            return existingOrThrow(existingRequest, jobId, partId, quantity, userId);
        }

        Job job = jobs.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("No job with id " + jobId));
        if (job.getStatus() != JobStatus.SCHEDULED) {
            throw new IllegalStateException("Reservations require a SCHEDULED job");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("quantity must be a positive whole number");
        }
        if (userId == null || userId.isBlank() || requestId == null || requestId.isBlank()) {
            throw new IllegalArgumentException("userId and requestId are required");
        }

        Part part = parts.findByIdForUpdate(partId)
                .orElseThrow(() -> new IllegalArgumentException("No part with id " + partId));
        existingRequest = reservations.findByRequestId(requestId).orElse(null);
        if (existingRequest != null) {
            return existingOrThrow(existingRequest, jobId, partId, quantity, userId);
        }

        int available = availableQuantity(part);
        if (available < quantity) {
            throw new IllegalStateException(
                    "Part unavailable: requested " + quantity + ", available " + available
                            + ", short by " + (quantity - available));
        }

        final boolean approved;
        try {
            approved = reservationCritic.approve(job, part, quantity, userId);
        } catch (RuntimeException exception) {
            throw new ReservationCriticUnavailableException(exception);
        }
        if (!approved) {
            throw new IllegalStateException("Reservation critic rejected the request");
        }

        Reservation reservation = new Reservation(
                UUID.randomUUID(),
                jobId,
                partId,
                quantity,
                userId,
                requestId,
                Instant.now(),
                ReservationStatus.ACTIVE);
        return reservations.save(reservation);
    }

    private PartAvailability toAvailability(Part part) {
        return new PartAvailability(
                part.getId(),
                part.getName(),
                part.getOnHandQuantity(),
                availableQuantity(part));
    }

    private int availableQuantity(Part part) {
        int reserved = reservations.findByPartIdAndStatus(part.getId(), ReservationStatus.ACTIVE).stream()
                .mapToInt(Reservation::getQuantity)
                .sum();
        return part.getOnHandQuantity() - reserved;
    }

    private Reservation existingOrThrow(
            Reservation existing,
            Long jobId,
            String partId,
            int quantity,
            String userId) {
        if (existing.getJobId().equals(jobId)
                && existing.getPartId().equals(partId)
                && existing.getQuantity() == quantity
                && existing.getUserId().equals(userId)) {
            return existing;
        }
        throw new IllegalStateException("requestId is already associated with a different reservation");
    }
}
