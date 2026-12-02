package com.serviceforge.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "reservations",
        uniqueConstraints = @UniqueConstraint(name = "uk_reservations_request_id", columnNames = "request_id"))
public class Reservation {

    @Id
    private UUID id;

    @Column(name = "job_id", nullable = false)
    private Long jobId;

    @Column(name = "part_id", nullable = false, length = 100)
    private String partId;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "request_id", nullable = false)
    private String requestId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus status;

    protected Reservation() {
    }

    public Reservation(UUID id, Long jobId, String partId, int quantity, String userId,
                       String requestId, Instant createdAt, ReservationStatus status) {
        this.id = id;
        this.jobId = jobId;
        this.partId = partId;
        this.quantity = quantity;
        this.userId = userId;
        this.requestId = requestId;
        this.createdAt = createdAt;
        this.status = status;
    }

    public UUID getId() {
        return id;
    }

    public Long getJobId() {
        return jobId;
    }

    public String getPartId() {
        return partId;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getUserId() {
        return userId;
    }

    public String getRequestId() {
        return requestId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public ReservationStatus getStatus() {
        return status;
    }

}
