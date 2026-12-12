package com.community.volunteer.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class ErrorHandlingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithUserDetails("volunteer1@example.com")
    void missingEventRendersFriendly404Page() throws Exception {
        mockMvc.perform(get("/events/999999"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }

    @Test
    @WithUserDetails("coordinator@example.com")
    void unassignedCoordinatorEventRendersFriendly403Page() throws Exception {
        // Coordinator 1 trying to access an event owned by Coordinator 2 (e.g. 'Community Blood Donation Camp')
        mockMvc.perform(get("/coordinator/events/2"))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"));
    }
}
