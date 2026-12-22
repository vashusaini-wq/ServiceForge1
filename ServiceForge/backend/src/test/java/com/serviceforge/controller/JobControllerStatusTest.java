package com.serviceforge.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** HTTP-layer coverage for PATCH /api/jobs/{jobId}/status: 200, 400 and 404 mappings. */
@SpringBootTest
@AutoConfigureMockMvc
class JobControllerStatusTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void validStatusReturns200WithUpdatedJob() throws Exception {
        mockMvc.perform(patch("/api/jobs/1/status")
                        .contentType("application/json")
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void invalidStatusReturns400WithApiError() throws Exception {
        mockMvc.perform(patch("/api/jobs/1/status")
                        .contentType("application/json")
                        .content("{\"status\":\"NOT_A_REAL_STATUS\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void paddedStatusReturns400WithApiError() throws Exception {
        mockMvc.perform(patch("/api/jobs/1/status")
                        .contentType("application/json")
                        .content("{\"status\":\" COMPLETED \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void unknownJobIdReturns404WithApiError() throws Exception {
        mockMvc.perform(patch("/api/jobs/999999/status")
                        .contentType("application/json")
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }
}
