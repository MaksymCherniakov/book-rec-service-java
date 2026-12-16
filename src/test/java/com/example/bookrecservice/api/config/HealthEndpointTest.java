package com.example.bookrecservice.api.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// the health check that Docker Compose calls without a token; needs PostgreSQL from Docker Compose, like the other
// database tests, because the health includes the database
@SpringBootTest
@AutoConfigureMockMvc
class HealthEndpointTest {

    private static final String HEALTH_URL = "/actuator/health";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void health_shouldReturnUp_whenNoTokenIsSent() throws Exception {

        mockMvc.perform(get(HEALTH_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

    }

}
