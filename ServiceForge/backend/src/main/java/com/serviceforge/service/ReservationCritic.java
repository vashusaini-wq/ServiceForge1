package com.serviceforge.service;

import com.serviceforge.model.Job;
import com.serviceforge.model.Part;

public interface ReservationCritic {

    boolean approve(Job job, Part part, int quantity, String userId);
}
