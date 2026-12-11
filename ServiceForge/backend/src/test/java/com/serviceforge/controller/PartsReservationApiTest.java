package com.serviceforge.controller;

import com.serviceforge.dto.PartAvailability;
import com.serviceforge.dto.BatchReservationResponse;
import com.serviceforge.dto.ReservationSummary;
import com.serviceforge.data.JobRepository;
import com.serviceforge.data.PartRepository;
import com.serviceforge.data.ReservationRepository;
import com.serviceforge.model.Job;
import com.serviceforge.model.JobStatus;
import com.serviceforge.model.Part;
import com.serviceforge.model.Reservation;
import com.serviceforge.model.ReservationStatus;
import com.serviceforge.dto.ReservationLineResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.List;

import java.util.Map;
import java.util.Arrays;
import java.util.UUID;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.dao.QueryTimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PartsReservationApiTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JobRepository jobs;

    @Autowired
    private PartRepository parts;

    @SpyBean
    private ReservationRepository reservations;

    @BeforeEach
    void clearReservations() {
        reservations.deleteAll();
    }

    @Test
    void partStockAndReservationFlowIsAvailableOverHttp() {
        String baseUrl = "http://localhost:" + port + "/api";
        Job job = jobs.findAll().get(0);
        String jobReservationsUrl = baseUrl + "/jobs/" + job.getId() + "/reservations";
        ResponseEntity<PartAvailability[]> initial = restTemplate.getForEntity(
                baseUrl + "/parts",
                PartAvailability[].class);

        assertEquals(HttpStatus.OK, initial.getStatusCode());
        assertNotNull(initial.getBody());
        PartAvailability clutch = Arrays.stream(initial.getBody())
                .filter(part -> part.getPartId().equals("P-100"))
                .findFirst()
                .orElseThrow();
        assertEquals(1, clutch.getAvailableQuantity());

        Map<String, Object> request = Map.of(
                "partId", "P-100",
                "quantity", 1,
                "userId", "client-controlled-value",
                "requestId", "api-round-trip-1");
        ResponseEntity<Reservation> created = restTemplate.postForEntity(
                jobReservationsUrl,
                request,
                Reservation.class);

        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        assertNotNull(created.getBody());
        assertEquals("dispatcher", created.getBody().getUserId());

        ResponseEntity<ReservationSummary[]> jobReservations = restTemplate.getForEntity(
                jobReservationsUrl,
                ReservationSummary[].class);
        assertEquals(HttpStatus.OK, jobReservations.getStatusCode());
        assertNotNull(jobReservations.getBody());
        assertEquals(1, jobReservations.getBody().length);
        assertEquals("P-100", jobReservations.getBody()[0].partId());
        assertEquals(1, jobReservations.getBody()[0].quantity());

        ResponseEntity<Reservation> retry = restTemplate.postForEntity(
                jobReservationsUrl,
                request,
                Reservation.class);
        assertEquals(HttpStatus.CREATED, retry.getStatusCode());
        assertNotNull(retry.getBody());
        assertEquals(created.getBody().getId(), retry.getBody().getId());

        ResponseEntity<PartAvailability> afterReservation = restTemplate.getForEntity(
                baseUrl + "/parts/P-100/availability",
                PartAvailability.class);
        assertEquals(HttpStatus.OK, afterReservation.getStatusCode());
        assertNotNull(afterReservation.getBody());
        assertEquals(0, afterReservation.getBody().getAvailableQuantity());
    }

    @Test
    void jobContextAvailabilityAndBatchReservationReturnIndependentLineResults() {
        Job job = jobs.findAll().get(0);
        String baseUrl = "http://localhost:" + port + "/api";
        ResponseEntity<PartAvailability> initial = restTemplate.getForEntity(
                baseUrl + "/jobs/" + job.getId() + "/parts/P-100/availability",
                PartAvailability.class);
        assertEquals(HttpStatus.OK, initial.getStatusCode());
        assertEquals(1, initial.getBody().getAvailableQuantity());
        assertEquals(0, reservations.count());

        String url = baseUrl + "/jobs/" + job.getId() + "/reservations/batch";
        String request = """
                {"lines":[
                  {"partId":"P-100","quantity":2,"requestId":"batch-short-1"},
                  {"partId":"P-100","quantity":1,"requestId":"batch-full-1","userId":"untrusted"}
                ]}
                """;
        ResponseEntity<BatchReservationResponse> response = restTemplate.postForEntity(
                url, requestEntity(request), BatchReservationResponse.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().getLines().size());
        ReservationLineResult shortLine = response.getBody().getLines().get(0);
        assertEquals("SHORT", shortLine.getOutcome());
        assertEquals(1, shortLine.getAvailableQuantity());
        assertEquals(1, shortLine.getShortageQuantity());
        ReservationLineResult fullLine = response.getBody().getLines().get(1);
        assertEquals("RESERVED", fullLine.getOutcome());
        assertEquals(1, fullLine.getRequestedQuantity());
        assertEquals(0, fullLine.getShortageQuantity());
        assertEquals(1, reservations.count());
        assertEquals("dispatcher", reservations.findAll().get(0).getUserId());

        ResponseEntity<BatchReservationResponse> retry = restTemplate.postForEntity(
                url, requestEntity(request), BatchReservationResponse.class);
        assertEquals(HttpStatus.OK, retry.getStatusCode());
        assertEquals(fullLine.getReservationId(), retry.getBody().getLines().get(1).getReservationId());
        assertEquals(1, reservations.count());

        String mismatchedRequest = """
                {"lines":[{"partId":"P-100","quantity":2,"requestId":"batch-full-1"}]}
                """;
        ResponseEntity<String> mismatch = restTemplate.postForEntity(
                url, requestEntity(mismatchedRequest), String.class);
        assertEquals(HttpStatus.CONFLICT, mismatch.getStatusCode());
        assertEquals(1, reservations.count());
    }

    @Test
    void batchReservesDistinctStockedSkuWhenAnotherSkuIsShort() {
        Job job = jobs.findAll().get(0);
        String stockedPartId = "API-DISTINCT-" + UUID.randomUUID();
        parts.saveAndFlush(new Part(stockedPartId, "Distinct SKU test part", 2));
        String url = "http://localhost:" + port + "/api/jobs/" + job.getId() + "/reservations/batch";
        String request = """
                {"lines":[
                  {"partId":"P-100","quantity":2,"requestId":"distinct-short-%s"},
                  {"partId":"%s","quantity":1,"requestId":"distinct-stocked-%s"}
                ]}
                """.formatted(UUID.randomUUID(), stockedPartId, UUID.randomUUID());

        ResponseEntity<BatchReservationResponse> response = restTemplate.postForEntity(
                url, requestEntity(request), BatchReservationResponse.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("SHORT", response.getBody().getLines().get(0).getOutcome());
        assertEquals("RESERVED", response.getBody().getLines().get(1).getOutcome());
        assertEquals(1, reservations.count());
        Reservation persisted = reservations.findAll().get(0);
        assertEquals(stockedPartId, persisted.getPartId());
        assertEquals(1, persisted.getQuantity());
    }

    @Test
    void batchWithDuplicatePartLinesChecksStockPerLine() {
        Job job = jobs.findAll().get(0);
        String partId = "API-DUP-" + UUID.randomUUID();
        parts.saveAndFlush(new Part(partId, "Duplicate line test part", 3));
        String url = "http://localhost:" + port + "/api/jobs/" + job.getId() + "/reservations/batch";
        String request = """
                {"lines":[
                  {"partId":"%s","quantity":2,"requestId":"dup-first-%s"},
                  {"partId":"%s","quantity":2,"requestId":"dup-second-%s"}
                ]}
                """.formatted(partId, UUID.randomUUID(), partId, UUID.randomUUID());

        ResponseEntity<BatchReservationResponse> response = restTemplate.postForEntity(
                url, requestEntity(request), BatchReservationResponse.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("RESERVED", response.getBody().getLines().get(0).getOutcome());
        assertEquals("SHORT", response.getBody().getLines().get(1).getOutcome());
        assertEquals(1, reservations.findByPartIdAndStatus(partId, ReservationStatus.ACTIVE).size());
        assertEquals(2, reservations.findByPartIdAndStatus(partId, ReservationStatus.ACTIVE).get(0).getQuantity());
    }

    @Test
    void batchRejectsOversizeLineListBeforeAnyWrite() {
        Job job = jobs.findAll().get(0);
        String partId = "API-OVERSIZE-" + UUID.randomUUID();
        parts.saveAndFlush(new Part(partId, "Oversize batch test part", 100));
        String url = "http://localhost:" + port + "/api/jobs/" + job.getId() + "/reservations/batch";
        StringBuilder lines = new StringBuilder();
        for (int index = 0; index < 21; index++) {
            if (index > 0) {
                lines.append(',');
            }
            lines.append("{\"partId\":\"%s\",\"quantity\":1,\"requestId\":\"oversize-%s\"}"
                    .formatted(partId, UUID.randomUUID()));
        }

        ResponseEntity<String> response = restTemplate.postForEntity(
                url, requestEntity("{\"lines\":[" + lines + "]}"), String.class);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(0, reservations.findByPartIdAndStatus(partId, ReservationStatus.ACTIVE).size());
    }

    @Test
    void batchRejectsDuplicateRequestIdWithinOneBatchBeforeAnyWrite() {
        Job job = jobs.findAll().get(0);
        String partId = "API-DUPREQ-" + UUID.randomUUID();
        parts.saveAndFlush(new Part(partId, "Duplicate request id test part", 5));
        String sharedRequestId = "dupreq-" + UUID.randomUUID();
        String url = "http://localhost:" + port + "/api/jobs/" + job.getId() + "/reservations/batch";
        String request = """
                {"lines":[
                  {"partId":"%s","quantity":1,"requestId":"%s"},
                  {"partId":"%s","quantity":1,"requestId":"%s"}
                ]}
                """.formatted(partId, sharedRequestId, partId, sharedRequestId);

        ResponseEntity<String> response = restTemplate.postForEntity(url, requestEntity(request), String.class);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(0, reservations.findByPartIdAndStatus(partId, ReservationStatus.ACTIVE).size());
    }

    @Test
    void batchRejectsZeroAndNegativeQuantitiesBeforeAnyWrite() {
        Job job = jobs.findAll().get(0);
        String partId = "API-ZERO-" + UUID.randomUUID();
        parts.saveAndFlush(new Part(partId, "Zero quantity batch test part", 5));
        String url = "http://localhost:" + port + "/api/jobs/" + job.getId() + "/reservations/batch";

        for (String quantity : List.of("0", "-1")) {
            String request = """
                    {"lines":[{"partId":"%s","quantity":%s,"requestId":"zero-%s"}]}
                    """.formatted(partId, quantity, UUID.randomUUID());

            ResponseEntity<String> response = restTemplate.postForEntity(
                    url, requestEntity(request), String.class);

            assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode(), "quantity " + quantity);
        }
        assertEquals(0, reservations.findByPartIdAndStatus(partId, ReservationStatus.ACTIVE).size());
    }

    @Test
    void batchRejectsInvalidOrMissingLinesBeforeAnyWrite() {
        Job job = jobs.findAll().get(0);
        String url = "http://localhost:" + port + "/api/jobs/" + job.getId() + "/reservations/batch";
        String invalidRequest = """
                {"lines":[
                  {"partId":"P-100","quantity":1,"requestId":"valid-first"},
                  {"partId":"P-100","quantity":1.5,"requestId":"invalid-second"}
                ]}
                """;
        ResponseEntity<String> invalid = restTemplate.postForEntity(
                url, requestEntity(invalidRequest), String.class);
        assertEquals(HttpStatus.BAD_REQUEST, invalid.getStatusCode());
        assertNotNull(invalid.getBody());
        assertTrue(invalid.getBody().contains("message"));
        assertEquals(0, reservations.count());

        String missingPartRequest = """
                {"lines":[
                  {"partId":"P-100","quantity":1,"requestId":"valid-line"},
                  {"partId":"MISSING","quantity":1,"requestId":"missing-part-line"}
                ]}
                """;
        ResponseEntity<String> missingPart = restTemplate.postForEntity(
                url, requestEntity(missingPartRequest), String.class);
        assertEquals(HttpStatus.NOT_FOUND, missingPart.getStatusCode());
        assertEquals(0, reservations.count());
    }

    @Test
    void jobContextAvailabilityRejectsMissingAndNonScheduledJobsWithApiError() {
        String baseUrl = "http://localhost:" + port + "/api/jobs/";
        ResponseEntity<String> missing = restTemplate.getForEntity(
                baseUrl + "999999999/parts/P-100/availability", String.class);
        assertEquals(HttpStatus.NOT_FOUND, missing.getStatusCode());
        assertTrue(missing.getBody().contains("message"));

        LocalDateTime start = LocalDateTime.now().plusDays(3);
        Job cancelled = jobs.save(new Job(
                null, 1L, "Cancelled test job", start, start.plusHours(1), JobStatus.CANCELLED));
        ResponseEntity<String> notScheduled = restTemplate.getForEntity(
                baseUrl + cancelled.getId() + "/parts/P-100/availability", String.class);
        assertEquals(HttpStatus.BAD_REQUEST, notScheduled.getStatusCode());
        assertTrue(notScheduled.getBody().contains("message"));
        assertEquals(0, reservations.count());
    }

    @Test
    void batchInfrastructureFailureReturnsApiErrorAndRollsBackSuccessfulEarlierLine() {
        Job job = jobs.findAll().get(0);
        String url = "http://localhost:" + port + "/api/jobs/" + job.getId() + "/reservations/batch";
        AtomicInteger activeReservationReads = new AtomicInteger();
        doAnswer(invocation -> {
            if (activeReservationReads.incrementAndGet() == 2) {
                throw new QueryTimeoutException("simulated batch stock-query failure");
            }
            return java.util.List.of();
        }).when(reservations).findByPartIdAndStatus(eq("P-100"), any());

        String request = """
                {"lines":[
                  {"partId":"P-100","quantity":1,"requestId":"failure-after-first-save"},
                  {"partId":"P-100","quantity":1,"requestId":"failure-on-second-line"}
                ]}
                """;
        ResponseEntity<String> response = restTemplate.postForEntity(
                url, requestEntity(request), String.class);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().contains("message"));
        assertEquals(0, reservations.count());
    }

    private HttpEntity<String> requestEntity(String body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(body, headers);
    }

    @Test
    void invalidQuantitiesAreRejectedWithoutCreatingReservations() {
        Job job = jobs.findAll().get(0);
        String url = "http://localhost:" + port + "/api/jobs/" + job.getId() + "/reservations";
        for (int quantity : new int[]{0, -1}) {
            Map<String, Object> request = Map.of(
                    "partId", "P-100",
                    "quantity", quantity,
                    "userId", "dispatcher",
                    "requestId", "invalid-quantity-" + quantity);
            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);
            assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        }

        Map<String, Object> tooLargeRequest = Map.of(
                "partId", "P-100",
                "quantity", 2_147_483_648L,
                "userId", "dispatcher",
                "requestId", "too-large-quantity");
        ResponseEntity<String> tooLargeResponse = restTemplate.postForEntity(
                url, tooLargeRequest, String.class);
        assertEquals(HttpStatus.BAD_REQUEST, tooLargeResponse.getStatusCode());

        Map<String, Object> maximumRequest = Map.of(
                "partId", "P-100",
                "quantity", Integer.MAX_VALUE,
                "requestId", "maximum-accepted-quantity");
        ResponseEntity<String> maximumResponse = restTemplate.postForEntity(
                url, maximumRequest, String.class);
        assertEquals(HttpStatus.CONFLICT, maximumResponse.getStatusCode());
        assertTrue(maximumResponse.getBody().contains("requested 2147483647, available 1"));
        assertEquals(0, reservations.count());

        String missingQuantityRequest = """
                {"partId":"P-100","userId":"dispatcher","requestId":"missing-quantity"}
                """;
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> missingQuantityResponse = restTemplate.exchange(
                url,
                HttpMethod.POST,
                new HttpEntity<>(missingQuantityRequest, headers),
                String.class);
        assertEquals(HttpStatus.BAD_REQUEST, missingQuantityResponse.getStatusCode());

        String fractionalRequest = """
                {"partId":"P-100","quantity":1.5,"userId":"dispatcher","requestId":"fractional-quantity"}
                """;
        ResponseEntity<String> fractionalResponse = restTemplate.exchange(
                url,
                HttpMethod.POST,
                new HttpEntity<>(fractionalRequest, headers),
                String.class);
        assertEquals(HttpStatus.BAD_REQUEST, fractionalResponse.getStatusCode());
        assertEquals(0, reservations.count());
    }

    @Test
    void legacySingleLineShortageStillReturnsConflictApiError() {
        Job job = jobs.findAll().get(0);
        String url = "http://localhost:" + port + "/api/jobs/" + job.getId() + "/reservations";
        Map<String, Object> request = Map.of(
                "partId", "P-100",
                "quantity", 2,
                "userId", "client-controlled-value",
                "requestId", "legacy-shortage");

        ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().contains("message"));
        assertTrue(response.getBody().contains("requested 2, available 1"));
        assertEquals(0, reservations.count());
    }
}
