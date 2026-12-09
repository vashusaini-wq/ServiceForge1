package com.serviceforge.service;

import com.serviceforge.data.JobRepository;
import com.serviceforge.data.PartRepository;
import com.serviceforge.data.ReservationRepository;
import com.serviceforge.model.Job;
import com.serviceforge.model.JobStatus;
import com.serviceforge.model.Part;
import com.serviceforge.model.Reservation;
import com.serviceforge.model.ReservationStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.time.LocalDateTime;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Explicitly enabled against an isolated PostgreSQL test database only:
 * -Dserviceforge.postgres.integration=true
 */
@EnabledIfSystemProperty(named = "serviceforge.postgres.integration", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("postgres-concurrency")
class PostgresReservationConcurrencyTest {

    private static final int ITERATIONS = 100;

    @Autowired
    private JobRepository jobs;

    @Autowired
    private PartRepository parts;

    @Autowired
    private ReservationRepository reservations;

    @Autowired
    private PartsReservationService service;

    @Autowired
    private DataSource dataSource;

    @MockBean
    private ReservationCritic reservationCritic;

    private String partId;
    private Long firstJobId;
    private Long secondJobId;

    @BeforeEach
    void seedDedicatedRows() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            if (!"serviceforge_feature2_review_test".equals(connection.getCatalog())) {
                throw new IllegalStateException(
                        "PostgreSQL concurrency tests require the isolated review test database");
            }
        }
        partId = "PG-REVIEW-" + UUID.randomUUID();
        parts.saveAndFlush(new Part(partId, "PostgreSQL concurrency review part", 1));

        LocalDateTime start = LocalDateTime.now().withSecond(0).withNano(0).plusDays(1);
        List<Job> seededJobs = jobs.saveAllAndFlush(List.of(
                new Job(null, 4L, "PostgreSQL concurrency review A",
                        start, start.plusHours(1), JobStatus.SCHEDULED),
                new Job(null, 5L, "PostgreSQL concurrency review B",
                        start.plusHours(2), start.plusHours(3), JobStatus.SCHEDULED)));
        firstJobId = seededJobs.get(0).getId();
        secondJobId = seededJobs.get(1).getId();
        when(reservationCritic.approve(any(), any(), anyInt(), anyString())).thenReturn(true);
    }

    @Test
    void concurrentDistinctRequestsCannotReserveTheSameLastUnitOnPostgres() throws Exception {
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            for (int iteration = 0; iteration < ITERATIONS; iteration++) {
                reservations.deleteAll(reservations.findByPartIdAndStatus(
                        partId, ReservationStatus.ACTIVE));
                reservations.flush();
                String firstRequestId = "pg-review-" + partId + "-" + iteration + "-a";
                String secondRequestId = "pg-review-" + partId + "-" + iteration + "-b";

                CountDownLatch ready = new CountDownLatch(2);
                CountDownLatch start = new CountDownLatch(1);
                Future<Outcome> first = workers.submit(() -> tryReserve(
                        firstJobId, firstRequestId, ready, start));
                Future<Outcome> second = workers.submit(() -> tryReserve(
                        secondJobId, secondRequestId, ready, start));

                assertTrue(ready.await(10, TimeUnit.SECONDS),
                        "both PostgreSQL reservation transactions must be ready");
                start.countDown();
                Outcome firstOutcome = first.get(30, TimeUnit.SECONDS);
                Outcome secondOutcome = second.get(30, TimeUnit.SECONDS);
                List<Outcome> outcomes = List.of(firstOutcome, secondOutcome);

                assertEquals(1L, outcomes.stream().filter(o -> o.kind().equals("RESERVED")).count(),
                        "exactly one distinct request must reserve the last unit");
                assertEquals(1L, outcomes.stream().filter(o -> o.kind().equals("INSUFFICIENT_STOCK")).count(),
                        "the losing request must receive the stock-shortage outcome");
                List<Reservation> active = reservations.findByPartIdAndStatus(
                        partId, ReservationStatus.ACTIVE);
                assertEquals(1, active.size(), "exactly one active unit must be persisted");
                assertEquals(1, active.get(0).getQuantity());
                assertTrue(outcomes.stream().anyMatch(o ->
                                o.kind().equals("RESERVED")
                                        && o.requestId().equals(active.get(0).getRequestId())),
                        "the persisted reservation must match the successful request outcome");
                assertEquals(0, service.getAvailability(partId).getAvailableQuantity(),
                        "final available quantity must be zero");
            }
        } finally {
            workers.shutdownNow();
            assertTrue(workers.awaitTermination(10, TimeUnit.SECONDS),
                    "reservation worker threads should terminate");
        }
    }

    private Outcome tryReserve(
            Long jobId,
            String requestId,
            CountDownLatch ready,
            CountDownLatch start) throws InterruptedException {
        ready.countDown();
        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("timed out waiting for concurrent reservation start");
        }
        try {
            Reservation reserved = service.reserve(jobId, partId, 1, requestId);
            return new Outcome("RESERVED", reserved.getRequestId());
        } catch (InsufficientStockException expected) {
            return new Outcome("INSUFFICIENT_STOCK", requestId);
        }
    }

    private record Outcome(String kind, String requestId) {
    }
}
