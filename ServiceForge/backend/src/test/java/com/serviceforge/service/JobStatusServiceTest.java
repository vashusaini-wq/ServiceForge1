package com.serviceforge.service;

import com.serviceforge.data.MockDataStore;
import com.serviceforge.exception.BadRequestException;
import com.serviceforge.model.Job;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Regression coverage for JobStatusService: valid update, invalid/blank status, unknown jobId, REQ-007 field isolation. */
class JobStatusServiceTest {

    private MockDataStore dataStore;
    private JobStatusService service;

    @BeforeEach
    void setUp() {
        dataStore = new MockDataStore();
        dataStore.seed();
        service = new JobStatusService(dataStore);
    }

    @Test
    void updatesJobStatusToAValidValue() {
        Job job = service.updateStatus(1L, "COMPLETED");

        assertEquals("COMPLETED", job.getStatus().name());
    }

    @Test
    void invalidStatusValueReturns400() {
        assertThrows(BadRequestException.class, () -> service.updateStatus(1L, "NOT_A_REAL_STATUS"));
    }

    @Test
    void blankStatusValueReturns400() {
        assertThrows(BadRequestException.class, () -> service.updateStatus(1L, ""));
    }

    @Test
    void paddedStatusValueReturns400() {
        assertThrows(BadRequestException.class, () -> service.updateStatus(1L, " COMPLETED "));
    }

    @Test
    void unknownJobIdReturns404() {
        assertThrows(IllegalArgumentException.class, () -> service.updateStatus(999L, "COMPLETED"));
    }

    @Test
    void patchRequestIgnoresTechnicianIdStartTimeEndTimeFields() {
        Job before = dataStore.findJobById(1L).orElseThrow();
        Long technicianId = before.getTechnicianId();
        var startTime = before.getStartTime();
        var endTime = before.getEndTime();
        String customerName = before.getCustomerName();

        Job after = service.updateStatus(1L, "COMPLETED");

        assertEquals(technicianId, after.getTechnicianId());
        assertEquals(startTime, after.getStartTime());
        assertEquals(endTime, after.getEndTime());
        assertEquals(customerName, after.getCustomerName());
    }
}
