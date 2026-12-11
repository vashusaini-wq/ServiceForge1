package com.serviceforge.service;

import com.serviceforge.model.Job;
import com.serviceforge.model.JobStatus;
import com.serviceforge.model.Part;
import org.springframework.stereotype.Component;

@Component
public class RuleBasedReservationCritic implements ReservationCritic {

    @Override
    public boolean approve(Job job, Part part, int quantity, String userId) {
        return job.getStatus() == JobStatus.SCHEDULED
                && part.getId() != null
                && quantity > 0
                && userId != null
                && !userId.isBlank();
    }
}
