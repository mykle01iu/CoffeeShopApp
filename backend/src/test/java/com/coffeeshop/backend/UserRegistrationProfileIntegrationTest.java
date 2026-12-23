package com.coffeeshop.backend;

import com.coffeeshop.backend.entity.User;
import com.coffeeshop.backend.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWYwMTIzNDU2Nzg5YWJjZGVm"})
@AutoConfigureMockMvc
class UserRegistrationProfileIntegrationTest {
    private final JsonMapper json = JsonMapper.builder().build();

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Test
    void registrationPersistsBirthdayAndGenderThenLoginGetAndPutKeepThemSynchronized() throws Exception {
        String email = email("profile-sync");
        String password = "IntegrationPassword123";
        String birthday = "2000-08-15";

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Profile Sync","email":"%s","password":"%s","birthday":"%s","gender":"female"}
                                """.formatted(email, password, birthday)))
                .andExpect(status().isOk());

        User saved = users.findByEmail(email).orElseThrow();
        assertEquals(LocalDate.parse(birthday), saved.getBirthday());
        assertEquals("FEMALE", saved.getGender());

        JsonNode login = json.readTree(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identifier":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        String token = login.get("token").asText();

        JsonNode profile = json.readTree(mvc.perform(get("/api/users/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(birthday, profile.get("birthday").asText());
        assertEquals("FEMALE", profile.get("gender").asText());

        String updatedBirthday = "1997-03-21";
        JsonNode updated = json.readTree(mvc.perform(put("/api/users/me").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Profile Sync Updated","birthday":"%s","gender":"OTHER"}
                                """.formatted(updatedBirthday)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(updatedBirthday, updated.get("birthday").asText());
        assertEquals("OTHER", updated.get("gender").asText());

        User persisted = users.findByEmail(email).orElseThrow();
        assertEquals(LocalDate.parse(updatedBirthday), persisted.getBirthday());
        assertEquals("OTHER", persisted.getGender());
    }

    @Test
    void oldRegistrationRequestWithoutBirthdayOrGenderRemainsCompatible() throws Exception {
        String email = email("profile-legacy");
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Legacy Client","email":"%s","password":"IntegrationPassword123"}
                                """.formatted(email)))
                .andExpect(status().isOk());

        User saved = users.findByEmail(email).orElseThrow();
        assertNull(saved.getBirthday());
        assertNull(saved.getGender());
    }

    @Test
    void registrationRejectsFutureBirthdayAndUnsupportedGender() throws Exception {
        String future = LocalDate.now().plusDays(1).toString();
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Future Birthday","email":"%s","password":"IntegrationPassword123","birthday":"%s"}
                                """.formatted(email("future"), future)))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Malformed Birthday","email":"%s","password":"IntegrationPassword123","birthday":"15-08-2000"}
                                """.formatted(email("malformed-date"))))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Invalid Gender","email":"%s","password":"IntegrationPassword123","gender":"UNKNOWN"}
                                """.formatted(email("gender"))))
                .andExpect(status().isBadRequest());
    }

    private String email(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().replace("-", "") + "@example.test";
    }

    private String bearer(String token) { return "Bearer " + token; }
}
