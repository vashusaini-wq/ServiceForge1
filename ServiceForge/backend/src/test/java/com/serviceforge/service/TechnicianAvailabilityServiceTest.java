package com.serviceforge.service;

import com.serviceforge.data.MockDataStore;
import com.serviceforge.exception.BadRequestException;
import com.serviceforge.model.Job;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regression coverage for technician booking conflicts and travel-buffer boundaries. */
class TechnicianAvailabilityServiceTest {

    private MockDataStore dataStore;
    private TechnicianAvailabilityService service;

    @BeforeEach
    void setUp() {
        dataStore = new MockDataStore();
        dataStore.seed();
        service = new TechnicianAvailabilityService(dataStore);
    }

    @Test
    void booksAJobForAnAvailableTechnician() {
        LocalDateTime start = LocalDateTime.now().withHour(17).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusHours(1);
        // The seeded 14:00-15:30 job reserves through 16:15.

        Job job = service.bookJob(1L, "New Customer", start, end);

        assertEquals("New Customer", job.getCustomerName());
        assertEquals(1L, job.getTechnicianId());
    }

    @Test
    void rejectsABookingAtAnIdenticalStartTimeAsAnExistingJob() {
        LocalDateTime start = LocalDateTime.now().withHour(9).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusHours(1);
        // Technician 1 already has a seeded job starting at 09:00 (see MockDataStore.seed()).

        assertThrows(IllegalStateException.class, () -> service.bookJob(1L, "Conflicting Customer", start, end));
    }

    @Test
    void rejectsABookingThatOverlapsAnExistingJobWithDifferentStartTime() {
        LocalDateTime start = LocalDateTime.now().withHour(10).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = LocalDateTime.now().withHour(11).withMinute(0).withSecond(0).withNano(0);
        // Technician 1 has a seeded 09:00-11:00 job.

        assertThrows(IllegalStateException.class, () -> service.bookJob(1L, "Conflicting Customer", start, end));
    }

    @Test
    void rejectsABookingDuringTheTravelBuffer() {
        LocalDateTime start = LocalDateTime.now().withHour(11).withMinute(30).withSecond(0).withNano(0);
        LocalDateTime end = start.plusHours(1);
        // The seeded 09:00-11:00 job reserves time through 11:45.

        assertThrows(IllegalStateException.class, () -> service.bookJob(1L, "Conflicting Customer", start, end));
    }

    @Test
    void allowsABookingAtTheEndOfTheTravelBuffer() {
        LocalDateTime start = LocalDateTime.now().withHour(11).withMinute(45).withSecond(0).withNano(0);
        LocalDateTime end = start.plusHours(1);

        Job job = service.bookJob(1L, "Available Customer", start, end);

        assertEquals("Available Customer", job.getCustomerName());
        assertEquals(1L, job.getTechnicianId());
    }

    @Test
    void allowsAnOverlappingBookingForADifferentTechnician() {
        LocalDateTime start = LocalDateTime.now().withHour(9).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusHours(2);

        Job job = service.bookJob(3L, "Different Technician Customer", start, end);

        assertEquals(3L, job.getTechnicianId());
    }

    @Test
    void throwsForAnUnknownTechnician() {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        LocalDateTime end = start.plusHours(1);

        assertThrows(IllegalArgumentException.class, () -> service.bookJob(999L, "Nobody", start, end));
    }

    @Test
    void concurrentConflictingBookingsForSameTechnicianYieldExactlyOneSuccess() throws Exception {
        int threads = 10;
        LocalDateTime start = LocalDateTime.now().withHour(13).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusHours(1);
        CountDownLatch startGate = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger conflicts = new AtomicInteger();
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        try {
            List<Future<Void>> results = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                Callable<Void> task = () -> {
                    startGate.await();
                    try {
                        service.bookJob(3L, "Racing Customer", start, end);
                        successes.incrementAndGet();
                    } catch (IllegalStateException e) {
                        conflicts.incrementAndGet();
                    }
                    return null;
                };
                results.add(executor.submit(task));
            }
            startGate.countDown();
            for (Future<Void> result : results) {
                result.get(10, TimeUnit.SECONDS);
            }
        } finally {
            executor.shutdownNow();
        }

        assertEquals(1, successes.get());
        assertEquals(threads - 1, conflicts.get());
        long jobsAtSlot = service.getJobsForTechnician(3L).stream()
                .filter(job -> job.getStartTime().equals(start))
                .count();
        assertEquals(1, jobsAtSlot);
    }

    @Test
    void concurrentBookingsForDifferentTechniciansAreNotSerialized() throws Exception {
        LocalDateTime start = LocalDateTime.now().withHour(13).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusHours(1);
        CountDownLatch lockHeld = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        Thread holder = new Thread(() -> {
            synchronized (dataStore.lockFor(1L)) {
                lockHeld.countDown();
                try {
                    release.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });
        holder.start();
        try {
            assertTrue(lockHeld.await(5, TimeUnit.SECONDS));

            Job job = assertTimeoutPreemptively(Duration.ofSeconds(5),
                    () -> service.bookJob(3L, "Other Technician Customer", start, end));

            assertEquals(3L, job.getTechnicianId());
        } finally {
            release.countDown();
            holder.join(TimeUnit.SECONDS.toMillis(5));
        }
    }

    @Test
    void rejectsEndTimeBeforeStartTime() {
        LocalDateTime start = LocalDateTime.now().withHour(13).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.minusHours(1);

        assertThrows(BadRequestException.class, () -> service.bookJob(3L, "Backwards Customer", start, end));
    }

    @Test
    void rejectsEndTimeEqualToStartTime() {
        LocalDateTime start = LocalDateTime.now().withHour(13).withMinute(0).withSecond(0).withNano(0);

        assertThrows(BadRequestException.class, () -> service.bookJob(3L, "Zero Duration Customer", start, start));
    }
}
