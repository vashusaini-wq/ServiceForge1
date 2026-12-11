package com.serviceforge.data;

import com.serviceforge.model.Job;
import com.serviceforge.model.JobStatus;
import com.serviceforge.model.Part;
import com.serviceforge.model.Technician;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class SeedDataInitializer implements ApplicationRunner {

    private final TechnicianRepository technicians;
    private final JobRepository jobs;
    private final PartRepository parts;

    public SeedDataInitializer(
            TechnicianRepository technicians,
            JobRepository jobs,
            PartRepository parts) {
        this.technicians = technicians;
        this.jobs = jobs;
        this.parts = parts;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        saveTechnicianIfMissing(1L, "Jordan Reyes", "North");
        saveTechnicianIfMissing(2L, "Priya Nair", "South");
        saveTechnicianIfMissing(3L, "Sam Okafor", "East");

        if (!parts.existsById("P-100")) {
            parts.save(new Part("P-100", "Compressor clutch", 1));
        }

        LocalDateTime today = LocalDateTime.now().withSecond(0).withNano(0);
        saveJobIfMissing("Acme Corp", new Job(null, 1L, "Acme Corp",
                today.withHour(9).withMinute(0),
                today.withHour(11).withMinute(0),
                JobStatus.SCHEDULED));
        saveJobIfMissing("Northwind Traders", new Job(null, 1L, "Northwind Traders",
                today.withHour(14).withMinute(0),
                today.withHour(15).withMinute(30),
                JobStatus.SCHEDULED));
        saveJobIfMissing("Globex", new Job(null, 2L, "Globex",
                today.withHour(10).withMinute(0),
                today.withHour(12).withMinute(0),
                JobStatus.SCHEDULED));
    }

    private void saveTechnicianIfMissing(Long id, String name, String region) {
        if (!technicians.existsById(id)) {
            technicians.save(new Technician(id, name, region));
        }
    }

    private void saveJobIfMissing(String customerName, Job job) {
        if (!jobs.existsByCustomerName(customerName)) {
            jobs.save(job);
        }
    }
}
