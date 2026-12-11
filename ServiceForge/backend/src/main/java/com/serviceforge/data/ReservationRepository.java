package com.serviceforge.data;

import com.serviceforge.model.Reservation;
import com.serviceforge.model.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReservationRepository extends JpaRepository<Reservation, UUID> {

    Optional<Reservation> findByRequestId(String requestId);

    List<Reservation> findByJobId(Long jobId);

    List<Reservation> findByPartIdAndStatus(String partId, ReservationStatus status);
}
