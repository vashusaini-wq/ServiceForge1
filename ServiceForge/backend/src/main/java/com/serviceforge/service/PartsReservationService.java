package com.serviceforge.service;

import com.serviceforge.data.JobRepository;
import com.serviceforge.data.PartRepository;
import com.serviceforge.data.ReservationRepository;
import com.serviceforge.dto.BatchReservationLineRequest;
import com.serviceforge.dto.BatchReservationResponse;
import com.serviceforge.dto.PartAvailability;
import com.serviceforge.dto.ReservationLineResult;
import com.serviceforge.dto.ReservationSummary;
import com.serviceforge.model.Job;
import com.serviceforge.model.JobStatus;
import com.serviceforge.model.Part;
import com.serviceforge.model.Reservation;
import com.serviceforge.model.ReservationStatus;
import org.springframework.stereotype.Service;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PartsReservationService {

    private static final String DISPATCHER_IDENTITY = "dispatcher";

    private final JobRepository jobs;
    private final PartRepository parts;
    private final ReservationRepository reservations;
    private final ReservationCritic reservationCritic;
    private final TransactionTemplate batchTransaction;

    public PartsReservationService(
            JobRepository jobs,
            PartRepository parts,
            ReservationRepository reservations,
            ReservationCritic reservationCritic,
            PlatformTransactionManager transactionManager) {
        this.jobs = jobs;
        this.parts = parts;
        this.reservations = reservations;
        this.reservationCritic = reservationCritic;
        this.batchTransaction = new TransactionTemplate(transactionManager);
    }

    @Transactional(readOnly = true)
    public List<PartAvailability> getAllAvailability() {
        return parts.findAll().stream().map(this::toAvailability).toList();
    }

    @Transactional(readOnly = true)
    public PartAvailability getAvailability(String partId) {
        Part part = parts.findById(partId)
                .orElseThrow(() -> new ResourceNotFoundException("No part with id " + partId));
        return toAvailability(part);
    }

    @Transactional(readOnly = true)
    public PartAvailability getAvailability(Long jobId, String partId) {
        requireScheduledJob(jobId);
        Part part = parts.findById(partId)
                .orElseThrow(() -> new ResourceNotFoundException("No part with id " + partId));
        return toAvailability(part);
    }

    @Transactional(readOnly = true)
    public List<ReservationSummary> getReservationsForJob(Long jobId) {
        if (!jobs.existsById(jobId)) {
            throw new ResourceNotFoundException("No job with id " + jobId);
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
    public Reservation reserve(Long jobId, String partId, int quantity, String requestId) {
        Reservation existingRequest = reservations.findByRequestId(requestId).orElse(null);
        if (existingRequest != null) {
            return existingOrThrow(existingRequest, jobId, partId, quantity);
        }

        Job job = requireScheduledJob(jobId);
        if (quantity < 1) {
            throw new InvalidReservationRequestException("quantity must be a positive whole number");
        }
        if (requestId == null || requestId.isBlank()) {
            throw new InvalidReservationRequestException("requestId is required");
        }

        Part part = parts.findByIdForUpdate(partId)
                .orElseThrow(() -> new ResourceNotFoundException("No part with id " + partId));
        existingRequest = reservations.findByRequestId(requestId).orElse(null);
        if (existingRequest != null) {
            return existingOrThrow(existingRequest, jobId, partId, quantity);
        }

        int available = availableQuantity(part);
        if (available < quantity) {
            throw new InsufficientStockException(
                    "Part unavailable: requested " + quantity + ", available " + available
                            + ", short by " + (quantity - available));
        }

        final boolean approved;
        try {
            approved = reservationCritic.approve(job, part, quantity, DISPATCHER_IDENTITY);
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
                DISPATCHER_IDENTITY,
                requestId,
                Instant.now(),
                ReservationStatus.ACTIVE);
        return reservations.save(reservation);
    }

    public BatchReservationResponse reserveBatch(Long jobId, List<BatchReservationLineRequest> lines) {
        try {
            return batchTransaction.execute(status -> reserveBatchInTransaction(jobId, lines));
        } catch (DataIntegrityViolationException concurrentRequestId) {
            // A request ID can race across batches locking different parts. The failed
            // transaction is rolled back before retrying and checking the winning row.
            return batchTransaction.execute(status -> reserveBatchInTransaction(jobId, lines));
        }
    }

    private BatchReservationResponse reserveBatchInTransaction(
            Long jobId,
            List<BatchReservationLineRequest> lines) {
        Job job = requireScheduledJob(jobId);
        if (lines == null || lines.isEmpty()) {
            throw new InvalidReservationRequestException("At least one reservation line is required");
        }

        List<Integer> quantities = new ArrayList<>(lines.size());
        for (BatchReservationLineRequest line : lines) {
            if (line == null || line.getPartId() == null || line.getPartId().isBlank()
                    || line.getRequestId() == null || line.getRequestId().isBlank()
                    || line.getQuantity() == null) {
                throw new InvalidReservationRequestException(
                        "Each line requires partId, a positive whole-number quantity, and requestId");
            }
            try {
                int quantity = line.getQuantity().intValueExact();
                if (quantity < 1) {
                    throw new ArithmeticException();
                }
                quantities.add(quantity);
            } catch (ArithmeticException exception) {
                throw new InvalidReservationRequestException("quantity must be a positive whole number");
            }
        }

        long distinctRequestIds = lines.stream()
                .map(BatchReservationLineRequest::getRequestId)
                .distinct()
                .count();
        if (distinctRequestIds != lines.size()) {
            throw new InvalidReservationRequestException("requestId must be unique within a batch");
        }

        List<String> sortedPartIds = lines.stream()
                .map(BatchReservationLineRequest::getPartId)
                .distinct()
                .sorted(Comparator.naturalOrder())
                .toList();
        Map<String, Part> lockedParts = new LinkedHashMap<>();
        for (String partId : sortedPartIds) {
            Part part = parts.findByIdForUpdate(partId)
                    .orElseThrow(() -> new ResourceNotFoundException("No part with id " + partId));
            lockedParts.put(partId, part);
        }

        for (int index = 0; index < lines.size(); index++) {
            BatchReservationLineRequest line = lines.get(index);
            Reservation prior = reservations.findByRequestId(line.getRequestId()).orElse(null);
            if (prior != null) {
                existingOrThrow(prior, jobId, line.getPartId(), quantities.get(index));
            }
        }

        List<ReservationLineResult> results = new ArrayList<>(lines.size());
        for (int index = 0; index < lines.size(); index++) {
            BatchReservationLineRequest line = lines.get(index);
            int quantity = quantities.get(index);
            Part part = lockedParts.get(line.getPartId());
            Reservation prior = reservations.findByRequestId(line.getRequestId()).orElse(null);
            if (prior != null) {
                existingOrThrow(prior, jobId, line.getPartId(), quantity);
                int availabilityWithoutThisReservation = availableQuantity(part) + prior.getQuantity();
                results.add(new ReservationLineResult(
                        line.getPartId(), quantity, availabilityWithoutThisReservation, 0,
                        "RESERVED", prior.getId()));
                continue;
            }

            int available = availableQuantity(part);
            if (available < quantity) {
                results.add(new ReservationLineResult(
                        line.getPartId(), quantity, available, quantity - available, "SHORT", null));
                continue;
            }

            final boolean approved;
            try {
                approved = reservationCritic.approve(job, part, quantity, DISPATCHER_IDENTITY);
            } catch (RuntimeException exception) {
                throw new ReservationCriticUnavailableException(exception);
            }
            if (!approved) {
                throw new IllegalStateException("Reservation critic rejected the request");
            }
            Reservation reservation = reservations.save(new Reservation(
                    UUID.randomUUID(),
                    jobId,
                    line.getPartId(),
                    quantity,
                    DISPATCHER_IDENTITY,
                    line.getRequestId(),
                    Instant.now(),
                    ReservationStatus.ACTIVE));
            results.add(new ReservationLineResult(
                    line.getPartId(), quantity, available, 0, "RESERVED", reservation.getId()));
        }
        return new BatchReservationResponse(results);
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

    private Job requireScheduledJob(Long jobId) {
        Job job = jobs.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("No job with id " + jobId));
        if (job.getStatus() != JobStatus.SCHEDULED) {
            throw new InvalidReservationRequestException("Reservations require a SCHEDULED job");
        }
        return job;
    }

    private Reservation existingOrThrow(
            Reservation existing,
            Long jobId,
            String partId,
            int quantity) {
        if (existing.getJobId().equals(jobId)
                && existing.getPartId().equals(partId)
                && existing.getQuantity() == quantity) {
            return existing;
        }
        throw new IllegalStateException("requestId is already associated with a different reservation");
    }
}
