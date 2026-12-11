package com.serviceforge.service;

import com.serviceforge.data.JobRepository;
import com.serviceforge.data.TechnicianRepository;
import com.serviceforge.model.Job;
import com.serviceforge.model.JobStatus;
import com.serviceforge.model.Technician;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Feature 1 — Technician Availability Calendar.
 *
 * See pipeline/features/feature-1-technician-availability.md for the spec this was built against,
 * and pipeline/decisions/feature-1-decisions.md for the decisions referenced below.
 */
@Service
public class TechnicianAvailabilityService {

    /**
     * Decision (see pipeline/decisions/feature-1-decisions.md): every booked job reserves an
     * additional 45-minute travel buffer on top of its own start/end time, to account for the
     * technician getting to the next job. This is what actually limits how many jobs can be
     * scheduled for one technician in a day — anything reasoning about daily capacity needs
     * this number, not a guess.
     */
    public static final int TRAVEL_BUFFER_MINUTES = 45;

    private final TechnicianRepository technicians;
    private final JobRepository jobs;

    public TechnicianAvailabilityService(TechnicianRepository technicians, JobRepository jobs) {
        this.technicians = technicians;
        this.jobs = jobs;
    }

    public List<Technician> getAllTechnicians() {
        return technicians.findAll();
    }

    public Optional<Technician> findTechnician(Long technicianId) {
        return technicians.findById(technicianId);
    }

    public List<Job> getJobsForTechnician(Long technicianId) {
        return jobs.findByTechnicianId(technicianId);
    }

    public List<Job> getAllJobs() {
        return jobs.findAll();
    }

    public Optional<Job> findJob(Long jobId) {
        return jobs.findById(jobId);
    }

    public List<Technician> findAvailableTechnicians(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw new IllegalArgumentException("startTime must be before endTime");
        }
        LocalDateTime reservedEnd = endTime.plusMinutes(TRAVEL_BUFFER_MINUTES);
        return technicians.findAll().stream()
                .filter(technician -> !hasConflict(
                        jobs.findByTechnicianId(technician.getId()), startTime, reservedEnd))
                .toList();
    }

    /**
     * Books a new job for a technician. Each job reserves the half-open interval from its start
     * through 45 minutes after its scheduled end, so bookings may meet at the reservation boundary.
     */
    @Transactional
    public Job bookJob(Long technicianId, String customerName, LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw new IllegalArgumentException("startTime must be before endTime");
        }
        Technician technician = technicians.findByIdForUpdate(technicianId)
                .orElseThrow(() -> new IllegalArgumentException("No technician with id " + technicianId));

        List<Job> existingJobs = jobs.findByTechnicianId(technicianId);

        LocalDateTime newReservedEnd = endTime.plusMinutes(TRAVEL_BUFFER_MINUTES);
        boolean hasConflict = hasConflict(existingJobs, startTime, newReservedEnd);

        if (hasConflict) {
            throw new IllegalStateException(
                    "Technician " + technician.getName() + " already has a job at " + startTime);
        }

        Job job = new Job(null, technicianId, customerName, startTime, endTime, JobStatus.SCHEDULED);
        return jobs.save(job);
    }

    private boolean hasConflict(List<Job> existingJobs, LocalDateTime startTime, LocalDateTime reservedEnd) {
        return existingJobs.stream().anyMatch(existing -> {
            LocalDateTime existingReservedEnd = existing.getEndTime().plusMinutes(TRAVEL_BUFFER_MINUTES);
            return existing.getStartTime().isBefore(reservedEnd)
                    && startTime.isBefore(existingReservedEnd);
        });
    }
}
