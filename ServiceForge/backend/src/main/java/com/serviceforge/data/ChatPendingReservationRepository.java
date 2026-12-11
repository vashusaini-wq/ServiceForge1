package com.serviceforge.data;

import com.serviceforge.model.ChatPendingReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface ChatPendingReservationRepository extends JpaRepository<ChatPendingReservation, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ChatPendingReservation> findByRequestId(String requestId);
}
