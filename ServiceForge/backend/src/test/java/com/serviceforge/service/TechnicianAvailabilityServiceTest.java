package com.serviceforge.service;

import com.serviceforge.data.JobRepository;
import com.serviceforge.data.ReservationRepository;
import com.serviceforge.model.Job;
import com.serviceforge.model.JobStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regression coverage for technician booking conflicts and travel-buffer boundaries. */
@SpringBootTest
class TechnicianAvailabilityServiceTest {

    @Autowired
    private JobRepository jobs;

    @Autowired
    private ReservationRepository reservations;

    @Autowired
    private TechnicianAvailabilityService service;

    @BeforeEach
    void setUp() {
        reservations.deleteAll();
        jobs.deleteAll();
        LocalDateTime today = LocalDateTime.now().withSecond(0).withNano(0);
        jobs.saveAll(List.of(
                new Job(null, 1L, "Acme Corp",
                        today.withHour(9).withMinute(0), today.withHour(11).withMinute(0),
                        JobStatus.SCHEDULED),
                new Job(null, 1L, "Northwind Traders",
                        today.withHour(14).withMinute(0), today.withHour(15).withMinute(30),
                        JobStatus.SCHEDULED),
                new Job(null, 2L, "Globex",
                        today.withHour(10).withMinute(0), today.withHour(12).withMinute(0),
                        JobStatus.SCHEDULED)));
    }

    @Test
    void booksAJobForAnAvailableTechnician() {
        LocalDateTime start = todayAt(17, 0);

        Job job = service.bookJob(1L, "New Customer", start, start.plusHours(1));

        assertEquals("New Customer", job.getCustomerName());
        assertEquals(1L, job.getTechnicianId());
    }

    @Test
    void rejectsABookingAtAnIdenticalStartTimeAsAnExistingJob() {
        LocalDateTime start = todayAt(9, 0);

        assertThrows(IllegalStateException.class,
                () -> service.bookJob(1L, "Conflicting Customer", start, start.plusHours(1)));
    }

    @Test
    void rejectsABookingThatOverlapsAnExistingJobWithDifferentStartTime() {
        LocalDateTime start = todayAt(10, 0);

        assertThrows(IllegalStateException.class,
                () -> service.bookJob(1L, "Conflicting Customer", start, start.plusHours(1)));
    }

    @Test
    void rejectsABookingDuringTheTravelBuffer() {
        LocalDateTime start = todayAt(11, 30);

        assertThrows(IllegalStateException.class,
                () -> service.bookJob(1L, "Conflicting Customer", start, start.plusHours(1)));
    }

    @Test
    void allowsABookingAtTheEndOfTheTravelBuffer() {
        LocalDateTime start = todayAt(11, 45);

        Job job = service.bookJob(1L, "Available Customer", start, start.plusHours(1));

        assertEquals("Available Customer", job.getCustomerName());
        assertEquals(1L, job.getTechnicianId());
    }

    @Test
    void allowsAnOverlappingBookingForADifferentTechnician() {
        LocalDateTime start = todayAt(9, 0);

        Job job = service.bookJob(3L, "Different Technician Customer", start, start.plusHours(2));

        assertEquals(3L, job.getTechnicianId());
    }

    @Test
    void availabilityLookupUsesExistingTravelBufferWithoutChangingJobs() {
        LocalDateTime start = todayAt(10, 0);
        long existingJobCount = jobs.count();

        var available = service.findAvailableTechnicians(start, start.plusHours(1));

        assertFalse(available.stream().anyMatch(technician -> technician.getId().equals(1L)));
        assertFalse(available.stream().anyMatch(technician -> technician.getId().equals(2L)));
        assertTrue(available.stream().anyMatch(technician -> technician.getId().equals(3L)));
        assertEquals(existingJobCount, jobs.count());
    }

    @Test
    void throwsForAnUnknownTechnician() {
        LocalDateTime start = LocalDateTime.now().plusDays(1);

        assertThrows(IllegalArgumentException.class,
                () -> service.bookJob(999L, "Nobody", start, start.plusHours(1)));
    }

    private LocalDateTime todayAt(int hour, int minute) {
        return LocalDateTime.now().withHour(hour).withMinute(minute).withSecond(0).withNano(0);
    }
}
