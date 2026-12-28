package com.ticketflow.customerservice.controllers;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
class CustomerControllerTest {

    @Autowired
    MockMvc mockMvc;

    private static String body(String email) {
        return """
        {"firstName":"John","lastName":"Doe","email":"%s","phone":"+212600000000"}
        """.formatted(email);
    }

    private static String uniqueEmail() {
        return UUID.randomUUID() + "@example.com";
    }

    @Test
    void createThenGetThenDelete() throws Exception {
        String location = mockMvc
            .perform(post("/api/v1/customers").with(admin()).contentType(MediaType.APPLICATION_JSON).content(body(uniqueEmail())))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andReturn()
            .getResponse()
            .getHeader("Location");

        mockMvc
            .perform(get(URI.create(location)).with(admin()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.firstName").value("John"));

        mockMvc.perform(delete(URI.create(location)).with(admin())).andExpect(status().isNoContent());

        mockMvc.perform(get(URI.create(location)).with(admin())).andExpect(status().isNotFound());
    }

    @Test
    void rejectsInvalidEmail() throws Exception {
        mockMvc
            .perform(post("/api/v1/customers").with(admin()).contentType(MediaType.APPLICATION_JSON).content(body("not-an-email")))
            .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsDuplicateEmail() throws Exception {
        String email = uniqueEmail();
        mockMvc
            .perform(post("/api/v1/customers").with(admin()).contentType(MediaType.APPLICATION_JSON).content(body(email)))
            .andExpect(status().isCreated());

        mockMvc
            .perform(post("/api/v1/customers").with(admin()).contentType(MediaType.APPLICATION_JSON).content(body(email)))
            .andExpect(status().isConflict());
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor admin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_admin"));
    }

    @Test
    void clientSeesOnlyOwnProfile() throws Exception {
        String subject = UUID.randomUUID().toString();
        var account = jwt().jwt(j -> j.subject(subject)
            .claim("email", uniqueEmail()).claim("given_name", "Sara").claim("family_name", "Test"));
        mockMvc.perform(get("/api/v1/customers/me").with(account)).andExpect(status().isOk());

        String other = mockMvc
            .perform(post("/api/v1/customers").with(admin()).contentType(MediaType.APPLICATION_JSON).content(body(uniqueEmail())))
            .andReturn().getResponse().getHeader("Location");
        mockMvc.perform(get(URI.create(other)).with(account)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/customers").with(account)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/customers/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void preferencesAndRecreatedAccount() throws Exception {
        String email = uniqueEmail();
        var first = jwt().jwt(j -> j.subject("a-" + email).claim("email", email).claim("email_verified", true));
        var recreated = jwt().jwt(j -> j.subject("b-" + email).claim("email", email).claim("email_verified", true));
        String disabled = "{\"notificationsEnabled\":false}";

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/v1/customers/me/preferences")
                .with(first).contentType(MediaType.APPLICATION_JSON).content(disabled))
            .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/customers/me/preferences").with(recreated))
            .andExpect(status().isOk())
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().json(disabled));
    }
}
