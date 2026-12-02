package com.serviceforge.data;

import com.serviceforge.model.Part;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PartRepository extends JpaRepository<Part, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select part from Part part where part.id = :id")
    Optional<Part> findByIdForUpdate(@Param("id") String id);
}
