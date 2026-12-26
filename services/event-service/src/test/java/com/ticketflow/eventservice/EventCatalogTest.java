package com.ticketflow.eventservice;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class EventCatalogTest {

    @Autowired
    MockMvc mockMvc;

    private String createDraft(String title) throws Exception {
        String json = """
        {"title":"%s","venue":"Casablanca","startsAt":"2027-05-01T19:00:00",
         "endsAt":"2027-05-01T22:00:00","capacity":10,"price":150}
        """.formatted(title);
        String body = mockMvc
            .perform(post("/api/v1/events").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("DRAFT"))
            .andReturn().getResponse().getContentAsString();
        return body.replaceAll(".*\\\"id\\\":(\\d+).*", "$1");
    }

    @Test
    void draftIsHiddenUntilPublished() throws Exception {
        String title = "Concert " + UUID.randomUUID();
        String url = "/api/v1/events/" + createDraft(title);

        mockMvc.perform(get(URI.create(url))).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/events").param("q", title))
            .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(post(URI.create(url + "/publish"))).andExpect(status().isOk());

        mockMvc.perform(get(URI.create(url))).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/events").param("q", title).param("maxPrice", "200"))
            .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(get("/api/v1/events").param("q", title).param("minPrice", "200"))
            .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void rejectsInvalidPageAndTransition() throws Exception {
        String url = "/api/v1/events/" + createDraft("Brouillon");

        mockMvc.perform(get("/api/v1/events").param("size", "500")).andExpect(status().isBadRequest());
        mockMvc.perform(post(URI.create(url + "/close"))).andExpect(status().isConflict());
    }
}
