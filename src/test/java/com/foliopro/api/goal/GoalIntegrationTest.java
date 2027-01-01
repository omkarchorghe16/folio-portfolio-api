package com.foliopro.api.goal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GoalIntegrationTest {
    private static final String GOALS = "/api/v1/users/{userId}/goals";
    private static final String CHIP = "{\"kind\":\"HOLDING\",\"reference\":\"chip\"}";
    private static final String FUND = "{\"kind\":\"FUND\",\"reference\":\"100001\"}";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        jdbc.update("DELETE FROM goal_links");
        jdbc.update("DELETE FROM goals");
    }

    private static String body(String country, String name, String day, String... links) {
        return """
                {"country":"%s","name":"%s","targetAmount":50000,"targetDate":"%s","links":[%s]}"""
                .formatted(country, name, day, String.join(",", links));
    }

    private ResultActions create(long userId, String body) throws Exception {
        return mvc.perform(post(GOALS, userId).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions change(long userId, String body) throws Exception {
        Long id = jdbc.queryForObject("SELECT MIN(id) FROM goals", Long.class);
        return mvc.perform(put(GOALS + "/{id}", userId, id).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void savesGoalsWithTheirHoldingsSoonestFirst() throws Exception {
        create(1, body("USA", "Retirement", "2050-01-01")).andExpect(status().isCreated());
        create(1, body("India", "House", "2030-06-01", CHIP, CHIP, FUND)).andExpect(status().isCreated());
        create(2, body("US", "Car", "2028-01-01", CHIP)).andExpect(status().isCreated());

        mvc.perform(get(GOALS, 1)).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("House", "Retirement")))
                .andExpect(jsonPath("$[1].country").value("US"))
                .andExpect(jsonPath("$[0].targetDate").value("2030-06-01"))
                .andExpect(jsonPath("$[0].links[*].reference", contains("CHIP", "100001")));
    }

    @Test
    void replacesValuesAndLinksAndKeepsTheCountry() throws Exception {
        create(1, body("India", "House", "2030-06-01", CHIP));
        change(1, body("India", "Flat", "2031-06-01", CHIP, FUND)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Flat")).andExpect(jsonPath("$.links", hasSize(2)));
        change(1, body("US", "Flat", "2031-06-01")).andExpect(status().isBadRequest());
        change(2, body("India", "Mine", "2031-06-01")).andExpect(status().isNotFound());
    }

    @Test
    void countsAHoldingForOneGoalOfACountryOnly() throws Exception {
        create(1, body("India", "House", "2030-06-01", CHIP));
        create(1, body("India", "Car", "2028-06-01", CHIP)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("CHIP already counts")));
        create(1, body("US", "Car", "2028-06-01", CHIP)).andExpect(status().isCreated());
    }

    @Test
    void refusesFundsInTheUsAndMissingValues() throws Exception {
        create(1, body("US", "Car", "2028-06-01", FUND)).andExpect(status().isBadRequest());
        create(1, body("US", " ", "2028-06-01")).andExpect(status().isBadRequest());
        create(1, "{\"country\":\"US\",\"name\":\"Car\",\"targetAmount\":0,\"targetDate\":\"2028-06-01\",\"links\":[]}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void deletingAGoalFreesItsHoldings() throws Exception {
        create(1, body("US", "Car", "2028-06-01", CHIP));
        Long id = jdbc.queryForObject("SELECT id FROM goals", Long.class);
        mvc.perform(delete(GOALS + "/{id}", 2, id)).andExpect(status().isNotFound());
        mvc.perform(delete(GOALS + "/{id}", 1, id)).andExpect(status().isNoContent());
        create(1, body("US", "House", "2030-06-01", CHIP)).andExpect(status().isCreated());
    }
}
