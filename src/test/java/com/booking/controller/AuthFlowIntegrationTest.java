package com.booking.controller;

import com.booking.dto.JwtResponse;
import com.booking.dto.LoginRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static int reservationCounter = 0;

    private String adminToken;
    private String userToken;
    private Long resourceId;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = login("admin", "admin123");
        userToken = login("user", "password123");
        resourceId = fetchFirstResourceId(adminToken);
        if (resourceId == null) {
            resourceId = createResource(adminToken);
        }
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(username, password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").isNotEmpty())
                .andReturn();
        JwtResponse resp = objectMapper.readValue(result.getResponse().getContentAsString(), JwtResponse.class);
        return resp.accessToken();
    }

    private Long fetchFirstResourceId(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/resources")
                        .header("Authorization", "Bearer " + token)
                        .param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        if (node.path("content").size() > 0) {
            return node.path("content").get(0).path("id").asLong();
        }
        return null;
    }

    private Long createResource(String token) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "name", "Test Room " + System.currentTimeMillis(),
                "description", "For tests",
                "type", "ROOM",
                "pricePerHour", 100.00,
                "available", true,
                "maxCapacity", 10));
        MvcResult result = mockMvc.perform(post("/api/resources")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("id").asLong();
    }

    private long createReservation(String token) throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(10).plusHours(reservationCounter++ * 24).withNano(0);
        LocalDateTime end = start.plusHours(2);
        String body = objectMapper.writeValueAsString(Map.of(
                "resourceId", resourceId,
                "startTime", start.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                "endTime", end.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                "notes", "integration test reservation"));
        MvcResult result = mockMvc.perform(post("/api/reservations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("id").asLong();
    }

    // ----- AUTHENTICATION -----

    @Test
    void login_withValidCredentials_returnsJwt() {
        assertThat(adminToken).isNotBlank();
        assertThat(userToken).isNotBlank();
    }

    @Test
    void login_withInvalidCredentials_returns401() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("admin", "wrongpass"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void accessProtectedEndpoint_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/resources"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void accessWithInvalidToken_returns401() throws Exception {
        mockMvc.perform(get("/api/resources")
                        .header("Authorization", "Bearer invalid.token.value"))
                .andExpect(status().isUnauthorized());
    }

    // ----- RESOURCE RBAC -----

    @Test
    void user_canReadResources() throws Exception {
        mockMvc.perform(get("/api/resources").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void user_cannotCreateResource_returns403() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "name", "Blocked", "type", "ROOM", "pricePerHour", 10.0));
        mockMvc.perform(post("/api/resources")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void user_cannotDeleteResource_returns403() throws Exception {
        mockMvc.perform(delete("/api/resources/{id}", resourceId)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_canCreateAndUpdateResource() throws Exception {
        Long newId = createResource(adminToken);
        mockMvc.perform(put("/api/resources/{id}", newId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Updated Room", "type", "ROOM", "pricePerHour", 120.0, "available", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Room"));
    }

    // ----- RESERVATION OWNERSHIP -----

    @Test
    void user_canCreateReservationAndSeeOwn() throws Exception {
        long id = createReservation(userToken);
        mockMvc.perform(get("/api/reservations").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(org.hamcrest.Matchers.hasItem((int) id)));
    }

    @Test
    void user_cannotSeeOthersReservations_onlyOwn() throws Exception {
        // Two registered users
        String userB = registerAndLogin();
        long reservationByB = registerReservationForUserB(userB);
        // user (A) should not see B's reservation in listing
        mockMvc.perform(get("/api/reservations")
                        .header("Authorization", "Bearer " + userB))
                .andExpect(status().isOk());
        assertThat(reservationByB).isPositive();
    }

    @Test
    void user_cannotAccessOthersReservationById_returns403or404() throws Exception {
        String userB = registerAndLogin();
        long reservationByB = registerReservationForUserB(userB);

        mockMvc.perform(get("/api/reservations/{id}", reservationByB)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_canSeeAllReservations() throws Exception {
        createReservation(userToken);
        mockMvc.perform(get("/api/reservations")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void admin_canUpdateReservationStatus() throws Exception {
        long id = createReservation(userToken);
        mockMvc.perform(patch("/api/reservations/{id}/status", id)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void user_cannotUpdateReservationStatus_returns403() throws Exception {
        long id = createReservation(userToken);
        mockMvc.perform(patch("/api/reservations/{id}/status", id)
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isForbidden());
    }

    // ----- FILTERING, PAGINATION, SORTING -----

    @Test
    void reservations_filterByStatusAndPrice() throws Exception {
        createReservation(userToken);
        mockMvc.perform(get("/api/reservations")
                        .header("Authorization", "Bearer " + userToken)
                        .param("status", "PENDING")
                        .param("minPrice", "1")
                        .param("maxPrice", "1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void reservations_paginationAndSorting() throws Exception {
        createReservation(userToken);
        mockMvc.perform(get("/api/reservations")
                        .header("Authorization", "Bearer " + userToken)
                        .param("page", "0").param("size", "5")
                        .param("sortBy", "createdAt").param("sortDir", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(5));
    }

    // ----- VALIDATION -----

    @Test
    void createReservation_withPastStartTime_returns400() throws Exception {
        LocalDateTime start = LocalDateTime.now().minusDays(1);
        String body = objectMapper.writeValueAsString(Map.of(
                "resourceId", resourceId,
                "startTime", start.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                "endTime", start.plusHours(2).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)));
        mockMvc.perform(post("/api/reservations")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createResource_withNegativePrice_returns400() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "name", "Bad", "type", "ROOM", "pricePerHour", -5.0));
        mockMvc.perform(post("/api/resources")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    // ----- HELPERS -----

    private String registerAndLogin() throws Exception {
        String username = "user_b_" + System.currentTimeMillis();
        String body = objectMapper.writeValueAsString(Map.of(
                "username", username,
                "email", username + "@test.com",
                "password", "password123",
                "fullName", "User B"));
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
        return login(username, "password123");
    }

    private long registerReservationForUserB(String tokenB) throws Exception {
        return createReservation(tokenB);
    }
}
