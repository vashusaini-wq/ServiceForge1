package com.serviceforge.data;

import com.serviceforge.model.Job;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobRepository extends JpaRepository<Job, Long> {

    List<Job> findByTechnicianId(Long technicianId);

    boolean existsByCustomerName(String customerName);
}
