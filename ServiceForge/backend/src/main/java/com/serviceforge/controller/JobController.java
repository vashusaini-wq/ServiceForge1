package com.serviceforge.controller;

import com.serviceforge.dto.ApiError;
import com.serviceforge.dto.BookJobRequest;
import com.serviceforge.dto.JobStatusUpdateRequest;
import com.serviceforge.exception.BadRequestException;
import com.serviceforge.model.Job;
import com.serviceforge.service.JobStatusService;
import com.serviceforge.service.TechnicianAvailabilityService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final TechnicianAvailabilityService availabilityService;
    private final JobStatusService jobStatusService;

    public JobController(TechnicianAvailabilityService availabilityService,
                          JobStatusService jobStatusService) {
        this.availabilityService = availabilityService;
        this.jobStatusService = jobStatusService;
    }

    @PatchMapping("/{jobId}/status")
    public ResponseEntity<?> updateJobStatus(@PathVariable Long jobId,
                                              @RequestBody JobStatusUpdateRequest request) {
        try {
            Job job = jobStatusService.updateStatus(jobId, request.getStatus());
            return ResponseEntity.ok(job);
        } catch (BadRequestException e) {
            return ResponseEntity.status(400).body(new ApiError(e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404).body(new ApiError(e.getMessage()));
        }
    }

    @PostMapping
    public ResponseEntity<?> bookJob(@Valid @RequestBody BookJobRequest request) {
        try {
            Job job = availabilityService.bookJob(
                    request.getTechnicianId(),
                    request.getCustomerName(),
                    request.getStartTime(),
                    request.getEndTime());
            return ResponseEntity.status(201).body(job);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404).body(new ApiError(e.getMessage()));
        } catch (BadRequestException e) {
            return ResponseEntity.status(400).body(new ApiError(e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(409).body(new ApiError(e.getMessage()));
        }
    }
}
