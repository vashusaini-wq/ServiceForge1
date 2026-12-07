package com.serviceforge.controller;

import com.serviceforge.dto.PartAvailability;
import com.serviceforge.dto.ReservationSummary;
import com.serviceforge.data.JobRepository;
import com.serviceforge.data.ReservationRepository;
import com.serviceforge.model.Job;
import com.serviceforge.model.Reservation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Map;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PartsReservationApiTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JobRepository jobs;

    @Autowired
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
                "userId", "dispatcher",
                "requestId", "api-round-trip-1");
        ResponseEntity<Reservation> created = restTemplate.postForEntity(
                jobReservationsUrl,
                request,
                Reservation.class);

        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        assertNotNull(created.getBody());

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
}
