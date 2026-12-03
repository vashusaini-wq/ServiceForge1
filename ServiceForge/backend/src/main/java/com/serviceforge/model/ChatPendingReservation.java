package com.serviceforge.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "chat_pending_reservations")
public class ChatPendingReservation {
    @Id
    @Column(name = "request_id", nullable = false, length = 255)
    private String requestId;
    @Column(name = "job_id", nullable = false)
    private Long jobId;
    @Column(nullable = false, length = 100)
    private String sku;
    @Column(nullable = false)
    private int quantity;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private PendingReservationStatus status;
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
    @Column(name = "result_json", columnDefinition = "TEXT")
    private String resultJson;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ChatPendingReservation() {}

    public ChatPendingReservation(String requestId, Long jobId, String sku, int quantity) {
        this.requestId = requestId;
        this.jobId = jobId;
        this.sku = sku;
        this.quantity = quantity;
        this.status = PendingReservationStatus.PENDING;
        Instant now = Instant.now();
        this.createdAt = now;
        this.expiresAt = now.plusSeconds(600);
    }

    public String getRequestId() { return requestId; }
    public Long getJobId() { return jobId; }
    public String getSku() { return sku; }
    public int getQuantity() { return quantity; }
    public PendingReservationStatus getStatus() { return status; }
    public void setStatus(PendingReservationStatus status) { this.status = status; }
    public Instant getExpiresAt() { return expiresAt; }
    public String getResultJson() { return resultJson; }
    public void setResultJson(String resultJson) { this.resultJson = resultJson; }
    public Instant getCreatedAt() { return createdAt; }
}
