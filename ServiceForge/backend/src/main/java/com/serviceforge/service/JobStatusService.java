package com.serviceforge.service;

import com.serviceforge.data.MockDataStore;
import com.serviceforge.exception.BadRequestException;
import com.serviceforge.model.Job;
import com.serviceforge.model.JobStatus;
import org.springframework.stereotype.Service;

@Service
public class JobStatusService {

    private final MockDataStore dataStore;

    public JobStatusService(MockDataStore dataStore) {
        this.dataStore = dataStore;
    }

    /**
     * Resolves jobId, validates rawStatus, applies it, and persists.
     * Throws IllegalArgumentException if jobId has no matching Job (-> 404, mapped by JobController).
     * Throws BadRequestException if rawStatus is null/blank or not a valid JobStatus constant (-> 400).
     * Mutates only Job.status; never touches technicianId/startTime/endTime (REQ-007 — Job exposes
     * no setter for those fields; this method must never call any mutator other than Job.setStatus).
     */
    public Job updateStatus(Long jobId, String rawStatus) {
        Job job = dataStore.findJobById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("No job with id " + jobId));

        if (rawStatus == null || rawStatus.isBlank()) {
            throw new BadRequestException("Status must not be blank");
        }

        JobStatus parsedStatus;
        try {
            parsedStatus = JobStatus.valueOf(rawStatus);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Unknown job status: " + rawStatus);
        }

        job.setStatus(parsedStatus);
        return job;
    }
}
