package com.ticketflow.eventservice;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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

    @Test
    void filtersByCityAndCategory() throws Exception {
        String name = "Musique " + UUID.randomUUID();
        String category = "{\"name\":\"" + name + "\"}";
        String body = mockMvc
            .perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(category))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        String categoryId = body.replaceAll(".*\"id\":(\\d+).*", "$1");
        mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(category))
            .andExpect(status().isConflict());

        String event = """
        {"title":"Festival","venue":"Salle A","city":"Rabat","categoryId":%s,
         "startsAt":"2027-06-01T19:00:00","endsAt":"2027-06-01T22:00:00","capacity":10,"price":100}
        """.formatted(categoryId);
        String created = mockMvc
            .perform(post("/api/v1/events").contentType(MediaType.APPLICATION_JSON).content(event))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.category.name").value(name))
            .andReturn().getResponse().getContentAsString();
        String eventId = created.replaceAll("^\\{\"id\":(\\d+).*", "$1");
        mockMvc.perform(post("/api/v1/events/" + eventId + "/publish")).andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/events").param("city", "rabat").param("categoryId", categoryId))
            .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(get("/api/v1/events").param("city", "Fès").param("categoryId", categoryId))
            .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void venueLimitsCapacityAndIsProtected() throws Exception {
        String venue = "{\"name\":\"Theatre\",\"address\":\"1 rue A\",\"city\":\"Rabat\",\"capacity\":20}";
        String body = mockMvc
            .perform(post("/api/v1/venues").contentType(MediaType.APPLICATION_JSON).content(venue))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        String venueId = body.replaceAll("^\\{\"id\":(\\d+).*", "$1");

        String event = """
        {"title":"Piece","venueId":%s,"startsAt":"2027-07-01T19:00:00",
         "endsAt":"2027-07-01T22:00:00","capacity":%d,"price":80}
        """;
        mockMvc.perform(post("/api/v1/events").contentType(MediaType.APPLICATION_JSON).content(event.formatted(venueId, 30)))
            .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/events").contentType(MediaType.APPLICATION_JSON).content(event.formatted(venueId, 10)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.venue").value("Theatre"))
            .andExpect(jsonPath("$.city").value("Rabat"));

        mockMvc.perform(delete(URI.create("/api/v1/venues/" + venueId))).andExpect(status().isConflict());
    }

    @Test
    void tiersLimitInventory() throws Exception {
        String url = "/api/v1/events/" + createDraft("Tarifs " + UUID.randomUUID());
        String internal = url.replace("/api/v1/events/", "/internal/events/") + "/reservations";

        mockMvc.perform(post(URI.create(url + "/tiers")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Trop\",\"price\":10,\"quota\":11}"))
            .andExpect(status().isBadRequest());
        String body = mockMvc
            .perform(post(URI.create(url + "/tiers")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"VIP\",\"price\":300,\"quota\":2}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        String tierId = body.replaceAll("^\\{\"id\":(\\d+).*", "$1");
        mockMvc.perform(post(URI.create(url + "/publish"))).andExpect(status().isOk());

        mockMvc.perform(post(internal).param("quantity", "1")).andExpect(status().isConflict());
        mockMvc.perform(post(internal).param("quantity", "3").param("tierId", tierId)).andExpect(status().isConflict());
        mockMvc.perform(post(internal).param("quantity", "2").param("tierId", tierId)).andExpect(status().isOk());
        mockMvc.perform(get(URI.create(url)))
            .andExpect(jsonPath("$.availableSeats").value(8))
            .andExpect(jsonPath("$.tiers[0].availableSeats").value(0));
    }
}
