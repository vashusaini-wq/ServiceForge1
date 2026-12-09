package com.serviceforge.service;

import com.serviceforge.data.JobRepository;
import com.serviceforge.data.PartRepository;
import com.serviceforge.data.ReservationRepository;
import com.serviceforge.dto.BatchReservationLineRequest;
import com.serviceforge.model.Job;
import com.serviceforge.model.JobStatus;
import com.serviceforge.model.Part;
import com.serviceforge.model.Reservation;
import com.serviceforge.model.ReservationStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

@SpringBootTest
class PartsReservationServiceTest {

    @Autowired
    private JobRepository jobs;

    @Autowired
    private PartRepository parts;

    @SpyBean
    private ReservationRepository reservations;

    @MockBean
    private ReservationCritic reservationCritic;

    @Autowired
    private PartsReservationService service;

    @Autowired
    private PlatformTransactionManager transactionManager;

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
        if (!parts.existsById("P-100")) {
            parts.save(new Part("P-100", "Compressor clutch", 1));
        }
        when(reservationCritic.approve(any(), any(), anyInt(), anyString())).thenReturn(true);
    }

    @Test
    void availabilityCheckDoesNotReserveStock() {
        assertEquals(1, service.getAvailability("P-100").getAvailableQuantity());
        assertEquals(0, reservations.count());
    }

    @Test
    void identicalRequestIdReturnsTheOriginalReservation() {
        Long jobId = firstJobId();
        Reservation first = service.reserve(jobId, "P-100", 1, "request-1");
        Reservation retry = service.reserve(jobId, "P-100", 1, "request-1");

        assertEquals(first.getId(), retry.getId());
        assertEquals(1, reservations.count());
        assertEquals(0, service.getAvailability("P-100").getAvailableQuantity());
    }

    @Test
    void requestIdCannotBeReusedWithDifferentPayload() {
        List<Job> existingJobs = jobs.findAll();
        service.reserve(existingJobs.get(0).getId(), "P-100", 1, "request-1");

        assertThrows(IllegalStateException.class,
                () -> service.reserve(existingJobs.get(1).getId(), "P-100", 1, "request-1"));
        assertEquals(1, reservations.count());
    }

    @Test
    void competingRequestsForLastPartCannotOversell() {
        Long jobId = firstJobId();
        CompletableFuture<Boolean> first =
                CompletableFuture.supplyAsync(() -> tryReserve(jobId, "request-a"));
        CompletableFuture<Boolean> second =
                CompletableFuture.supplyAsync(() -> tryReserve(jobId, "request-b"));

        CompletableFuture.allOf(first, second).join();

        assertEquals(1, Stream.of(first.join(), second.join()).filter(Boolean::booleanValue).count());
        assertEquals(1, reservations.findByPartIdAndStatus("P-100", ReservationStatus.ACTIVE).size());
        assertEquals(0, service.getAvailability("P-100").getAvailableQuantity());
    }

    @Test
    void criticRejectionAndUnavailabilityDoNotFinalizeReservation() {
        PartsReservationService rejectingService = new PartsReservationService(
                jobs, parts, reservations, (job, part, quantity, userId) -> false, transactionManager);
        Long jobId = firstJobId();
        assertThrows(IllegalStateException.class,
                () -> inTransaction(
                        () -> rejectingService.reserve(jobId, "P-100", 1, "reject")));
        assertEquals(0, reservations.count());

        PartsReservationService unavailableService = new PartsReservationService(
                jobs,
                parts,
                reservations,
                (job, part, quantity, userId) -> {
                    throw new IllegalStateException("critic unavailable");
                },
                transactionManager);
        assertThrows(ReservationCriticUnavailableException.class,
                () -> inTransaction(
                        () -> unavailableService.reserve(jobId, "P-100", 1, "unavailable")));
        assertTrue(reservations.findAll().isEmpty());
    }

    @Test
    void persistenceFailureLeavesNoReservationAndStockUnchanged() {
        Long jobId = firstJobId();
        doAnswer(invocation -> {
            throw new IllegalStateException("simulated reservation persistence failure");
        }).when(reservations).save(any(Reservation.class));

        assertThrows(IllegalStateException.class,
                () -> service.reserve(jobId, "P-100", 1, "rollback-after-insert"));

        assertEquals(0, reservations.count());
        assertEquals(1, service.getAvailability("P-100").getAvailableQuantity());
    }

    @Test
    void batchInfrastructureFailureRollsBackEarlierSuccessfulLines() {
        parts.save(new Part("P-200", "Second test part", 1));
        when(reservationCritic.approve(any(), any(), anyInt(), anyString()))
                .thenReturn(true)
                .thenThrow(new IllegalStateException("simulated downstream infrastructure failure"));

        assertThrows(ReservationCriticUnavailableException.class, () -> service.reserveBatch(
                firstJobId(),
                List.of(batchLine("P-100", 1, "batch-rollback-1"),
                        batchLine("P-200", 1, "batch-rollback-2"))));

        assertEquals(0, reservations.count());
        assertEquals(1, service.getAvailability("P-100").getAvailableQuantity());
        assertEquals(1, service.getAvailability("P-200").getAvailableQuantity());
    }

    @Test
    void availabilityResponseIsDistinctAndContainsAvailableQuantity() {
        var availability = service.getAvailability("P-100");
        assertEquals("Compressor clutch", availability.getName());
        assertEquals(1, availability.getOnHandQuantity());
        assertEquals(1, availability.getAvailableQuantity());
    }

    private Long firstJobId() {
        return jobs.findAll().get(0).getId();
    }

    private boolean tryReserve(Long jobId, String requestId) {
        try {
            service.reserve(jobId, "P-100", 1, requestId);
            return true;
        } catch (IllegalStateException exception) {
            return false;
        }
    }

    private <T> T inTransaction(java.util.function.Supplier<T> action) {
        return new TransactionTemplate(transactionManager).execute(status -> action.get());
    }

    private static BatchReservationLineRequest batchLine(String partId, int quantity, String requestId) {
        BatchReservationLineRequest line = new BatchReservationLineRequest();
        line.setPartId(partId);
        line.setQuantity(java.math.BigDecimal.valueOf(quantity));
        line.setRequestId(requestId);
        return line;
    }
}
