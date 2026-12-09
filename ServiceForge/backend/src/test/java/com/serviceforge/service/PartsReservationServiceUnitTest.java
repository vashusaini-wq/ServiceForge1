package com.serviceforge.service;

import com.serviceforge.data.JobRepository;
import com.serviceforge.data.PartRepository;
import com.serviceforge.data.ReservationRepository;
import com.serviceforge.data.TechnicianRepository;
import com.serviceforge.dto.BatchReservationLineRequest;
import com.serviceforge.dto.PartAvailability;
import com.serviceforge.model.Job;
import com.serviceforge.model.JobStatus;
import com.serviceforge.model.Part;
import com.serviceforge.model.Reservation;
import com.serviceforge.model.ReservationStatus;
import com.serviceforge.model.Technician;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.transaction.PlatformTransactionManager;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

class PartsReservationServiceUnitTest {

    private static final Long JOB_ID = 42L;
    private static final String PART_ID = "PART-1";

    private JobRepository jobs;
    private PartRepository parts;
    private ReservationRepository reservations;
    private ReservationCritic critic;
    private PartsReservationService service;
    private Job job;
    private Part part;

    @BeforeEach
    void setUp() {
        jobs = mock(JobRepository.class);
        parts = mock(PartRepository.class);
        reservations = mock(ReservationRepository.class);
        critic = mock(ReservationCritic.class);
        service = new PartsReservationService(
                jobs, parts, reservations, critic, mock(PlatformTransactionManager.class));
        job = scheduledJob(JOB_ID, 1L, JobStatus.SCHEDULED);
        part = new Part(PART_ID, "Test part", 5);

        when(jobs.findById(JOB_ID)).thenReturn(Optional.of(job));
        when(parts.findByIdForUpdate(PART_ID)).thenReturn(Optional.of(part));
        when(reservations.findByRequestId(anyString())).thenReturn(Optional.empty());
        when(reservations.findByPartIdAndStatus(anyString(), eq(ReservationStatus.ACTIVE)))
                .thenReturn(List.of());
        when(reservations.save(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(critic.approve(any(Job.class), any(Part.class), eq(2), eq("dispatcher")))
                .thenReturn(true);
    }

    @Test
    void validStockLookupReturnsContractFieldsWithoutCreatingReservation() {
        when(parts.findById(PART_ID)).thenReturn(Optional.of(part));

        PartAvailability result = service.getAvailability(PART_ID);

        assertEquals(PART_ID, result.getPartId());
        assertEquals("Test part", result.getName());
        assertEquals(5, result.getOnHandQuantity());
        assertEquals(5, result.getAvailableQuantity());
        verify(reservations, never()).save(any(Reservation.class));
    }

    @Test
    void validReservationStoresExactRequestedJobPartAndQuantity() {
        Long originalTechnicianId = job.getTechnicianId();
        LocalDateTime originalStart = job.getStartTime();
        LocalDateTime originalEnd = job.getEndTime();
        JobStatus originalStatus = job.getStatus();

        Reservation result = service.reserve(JOB_ID, PART_ID, 2, "request-1");

        assertEquals(JOB_ID, result.getJobId());
        assertEquals(PART_ID, result.getPartId());
        assertEquals(2, result.getQuantity());
        assertEquals(ReservationStatus.ACTIVE, result.getStatus());
        assertEquals(originalTechnicianId, job.getTechnicianId());
        assertEquals(originalStart, job.getStartTime());
        assertEquals(originalEnd, job.getEndTime());
        assertEquals(originalStatus, job.getStatus());
        verify(critic).approve(job, part, 2, "dispatcher");
        verify(reservations).save(any(Reservation.class));
    }

    @Test
    void shortStockRefusesWholeLineAndReportsAvailableAndShortfall() {
        when(reservations.findByPartIdAndStatus(PART_ID, ReservationStatus.ACTIVE))
                .thenReturn(List.of(activeReservation(PART_ID, 4)));

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> service.reserve(JOB_ID, PART_ID, 2, "short"));

        assertTrue(error.getMessage().contains("requested 2, available 1"));
        assertTrue(error.getMessage().contains("short by 1"));
        assertTrue(error.getMessage().contains("Part unavailable"));
        verify(critic, never()).approve(any(), any(), eq(2), anyString());
        verify(reservations, never()).save(any(Reservation.class));
    }

    @Test
    void unknownPartIsNotReportedAsZeroStockOrSaved() {
        when(parts.findByIdForUpdate("UNKNOWN")).thenReturn(Optional.empty());

        ResourceNotFoundException error = assertThrows(ResourceNotFoundException.class,
                () -> service.reserve(JOB_ID, "UNKNOWN", 1, "unknown"));

        assertTrue(error.getMessage().contains("UNKNOWN"));
        verify(critic, never()).approve(any(), any(), any(Integer.class), anyString());
        verify(reservations, never()).save(any(Reservation.class));
    }

    @Test
    void unknownJobIsRejectedBeforeStockOrCriticLookup() {
        when(jobs.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.reserve(999L, PART_ID, 1, "missing-job"));

        verify(parts, never()).findByIdForUpdate(anyString());
        verify(critic, never()).approve(any(), any(), any(Integer.class), anyString());
        verify(reservations, never()).save(any(Reservation.class));
    }

    @Test
    void nonScheduledJobIsRejected() {
        when(jobs.findById(JOB_ID)).thenReturn(Optional.of(scheduledJob(JOB_ID, 1L, JobStatus.CANCELLED)));

        assertThrows(InvalidReservationRequestException.class,
                () -> service.reserve(JOB_ID, PART_ID, 1, "cancelled"));

        verify(parts, never()).findByIdForUpdate(anyString());
        verify(reservations, never()).save(any(Reservation.class));
    }

    @Test
    void batchAgainstNonScheduledJobIsRejectedWithoutWrites() {
        when(jobs.findById(JOB_ID)).thenReturn(Optional.of(scheduledJob(JOB_ID, 1L, JobStatus.CANCELLED)));
        BatchReservationLineRequest line = new BatchReservationLineRequest();
        line.setPartId(PART_ID);
        line.setQuantity(java.math.BigDecimal.ONE);
        line.setRequestId("batch-cancelled");

        assertThrows(InvalidReservationRequestException.class,
                () -> service.reserveBatch(JOB_ID, List.of(line)));

        verify(parts, never()).findByIdForUpdate(anyString());
        verify(reservations, never()).save(any(Reservation.class));
    }

    @Test
    void zeroAndNegativeQuantitiesAreRejectedWithoutReservation() {
        assertThrows(InvalidReservationRequestException.class,
                () -> service.reserve(JOB_ID, PART_ID, 0, "zero"));
        assertThrows(InvalidReservationRequestException.class,
                () -> service.reserve(JOB_ID, PART_ID, -1, "negative"));

        verify(parts, never()).findByIdForUpdate(anyString());
        verify(reservations, never()).save(any(Reservation.class));
    }

    @Test
    void reservationDoesNotProceedWhenStockLookupTimesOut() {
        when(parts.findByIdForUpdate(PART_ID)).thenThrow(new QueryTimeoutException("stock lookup timed out"));

        assertThrows(QueryTimeoutException.class,
                () -> service.reserve(JOB_ID, PART_ID, 2, "timeout"));

        verify(critic, never()).approve(any(), any(), eq(2), anyString());
        verify(reservations, never()).save(any(Reservation.class));
    }

    @Test
    void batchLocksPartsInSortedOrderAndReturnsIndependentShortageResults() {
        Part second = new Part("PART-2", "Second part", 1);
        when(jobs.findById(JOB_ID)).thenReturn(Optional.of(job));
        when(parts.findByIdForUpdate("PART-2")).thenReturn(Optional.of(second));
        when(parts.findByIdForUpdate(PART_ID)).thenReturn(Optional.of(part));
        when(reservations.findByPartIdAndStatus(PART_ID, ReservationStatus.ACTIVE))
                .thenReturn(List.of(activeReservation(PART_ID, 4)));
        when(critic.approve(any(Job.class), any(Part.class), eq(1), eq("dispatcher"))).thenReturn(true);
        BatchReservationLineRequest secondLine = batchLine("PART-2", 1, "batch-2");
        BatchReservationLineRequest firstLine = batchLine(PART_ID, 2, "batch-1");

        var result = service.reserveBatch(JOB_ID, List.of(secondLine, firstLine));

        org.mockito.InOrder lockOrder = inOrder(parts);
        lockOrder.verify(parts).findByIdForUpdate(PART_ID);
        lockOrder.verify(parts).findByIdForUpdate("PART-2");
        assertEquals("RESERVED", result.getLines().get(0).getOutcome());
        assertEquals("SHORT", result.getLines().get(1).getOutcome());
        assertEquals(1, result.getLines().get(1).getAvailableQuantity());
        assertEquals(1, result.getLines().get(1).getShortageQuantity());
    }

    @Test
    void availabilityLookupTimeoutPropagatesInsteadOfReturningAFalseZero() {
        when(parts.findById(PART_ID)).thenThrow(new QueryTimeoutException("stock lookup timed out"));

        assertThrows(QueryTimeoutException.class, () -> service.getAvailability(PART_ID));

        verify(reservations, never()).save(any(Reservation.class));
    }

    @Test
    void inactiveReservationsDoNotReduceAvailability() {
        when(parts.findById(PART_ID)).thenReturn(Optional.of(part));
        when(reservations.findByPartIdAndStatus(PART_ID, ReservationStatus.ACTIVE)).thenReturn(List.of());

        assertEquals(5, service.getAvailability(PART_ID).getAvailableQuantity());
        verify(reservations).findByPartIdAndStatus(PART_ID, ReservationStatus.ACTIVE);
    }

    @Test
    void reservationRequestAndJobModelDoNotAcceptUntrustedNotes() {
        assertFalse(hasNotesField(com.serviceforge.dto.CreateReservationRequest.class));
        assertFalse(hasNotesField(com.serviceforge.dto.BookJobRequest.class));
        assertFalse(hasNotesField(Job.class));
    }

    @Test
    void reservationServiceSourceDoesNotDependOnTravelBufferOrCalendarService() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/com/serviceforge/service/PartsReservationService.java"));

        assertFalse(source.contains("TRAVEL_BUFFER_MINUTES"));
        assertFalse(source.contains("TechnicianAvailabilityService"));
    }

    @Test
    void schedulesThenChecksStockReservesAndReceivesCriticApprovalInProcess() {
        TechnicianRepository technicians = mock(TechnicianRepository.class);
        when(technicians.findByIdForUpdate(1L)).thenReturn(Optional.of(new Technician(1L, "Tech", "North")));
        when(jobs.findByTechnicianId(1L)).thenReturn(List.of());
        LocalDateTime start = LocalDateTime.now().plusDays(2).withSecond(0).withNano(0);
        when(jobs.save(any(Job.class))).thenReturn(
                new Job(JOB_ID, 1L, "Customer", start, start.plusHours(1), JobStatus.SCHEDULED));
        TechnicianAvailabilityService scheduling = new TechnicianAvailabilityService(technicians, jobs);
        when(parts.findById(PART_ID)).thenReturn(Optional.of(part));
        when(critic.approve(any(Job.class), any(Part.class), eq(2), eq("dispatcher"))).thenReturn(true);

        Job scheduled = scheduling.bookJob(1L, "Customer", start, start.plusHours(1));
        when(jobs.findById(JOB_ID)).thenReturn(Optional.of(scheduled));
        PartAvailability stock = service.getAvailability(PART_ID);
        Reservation reservation = service.reserve(
                scheduled.getId(), PART_ID, 2, "scheduled-flow");

        assertEquals(JOB_ID, reservation.getJobId());
        assertEquals(5, stock.getAvailableQuantity());
        assertEquals(2, reservation.getQuantity());
        verify(critic).approve(scheduled, part, 2, "dispatcher");
    }

    @Test
    void rejectedFeatureOneBookingDoesNotProceedToStockReservation() {
        TechnicianRepository technicians = mock(TechnicianRepository.class);
        when(technicians.findByIdForUpdate(1L)).thenReturn(Optional.of(new Technician(1L, "Tech", "North")));
        LocalDateTime occupiedStart = LocalDateTime.now().plusDays(2).withSecond(0).withNano(0);
        Job existing = new Job(7L, 1L, "Existing", occupiedStart, occupiedStart.plusHours(1),
                JobStatus.SCHEDULED);
        when(jobs.findByTechnicianId(1L)).thenReturn(List.of(existing));
        TechnicianAvailabilityService scheduling = new TechnicianAvailabilityService(technicians, jobs);

        assertThrows(IllegalStateException.class,
                () -> scheduling.bookJob(1L, "Conflicting", occupiedStart.plusMinutes(30),
                        occupiedStart.plusHours(2)));

        verify(jobs, never()).save(any(Job.class));
        verify(reservations, never()).save(any(Reservation.class));
        verify(parts, never()).findByIdForUpdate(anyString());
    }

    private static boolean hasNotesField(Class<?> type) {
        return List.of(type.getDeclaredFields()).stream()
                .anyMatch(field -> field.getName().toLowerCase().contains("note"));
    }

    private static Job scheduledJob(Long id, Long technicianId, JobStatus status) {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        return new Job(id, technicianId, "Customer", start, start.plusHours(1), status);
    }

    private static Reservation activeReservation(String partId, int quantity) {
        return new Reservation(
                java.util.UUID.randomUUID(),
                7L,
                partId,
                quantity,
                "other-dispatcher",
                "existing-" + quantity,
                java.time.Instant.now(),
                ReservationStatus.ACTIVE);
    }

    private static BatchReservationLineRequest batchLine(String partId, int quantity, String requestId) {
        BatchReservationLineRequest line = new BatchReservationLineRequest();
        line.setPartId(partId);
        line.setQuantity(java.math.BigDecimal.valueOf(quantity));
        line.setRequestId(requestId);
        return line;
    }
}
