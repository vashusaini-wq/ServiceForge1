package com.serviceforge.data;

import com.serviceforge.model.Technician;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TechnicianRepository extends JpaRepository<Technician, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select technician from Technician technician where technician.id = :id")
    Optional<Technician> findByIdForUpdate(@Param("id") Long id);
}
