package com.foliopro.api.sector;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SectorOrderIntegrationTest {
    private static final String URL = "/api/v1/users/{userId}/sector-order/{market}";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        jdbc.update("DELETE FROM sector_orders_usa");
        jdbc.update("DELETE FROM sector_orders_india");
    }

    private ResultActions replace(long userId, String market, String body) throws Exception {
        return mvc.perform(put(URL, userId, market).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void savesTheOrderAndReplacesIt() throws Exception {
        replace(1, "us", "{\"sectorIds\":[9,4,7]}").andExpect(status().isOk());
        replace(1, "us", "{\"sectorIds\":[7,9,4,2]}").andExpect(status().isOk())
                .andExpect(jsonPath("$.sectorIds", contains(7, 9, 4, 2)));

        mvc.perform(get(URL, 1, "us")).andExpect(status().isOk())
                .andExpect(jsonPath("$.market").value("US"))
                .andExpect(jsonPath("$.sectorIds", contains(7, 9, 4, 2)));
        assertThat(jdbc.queryForList(
                "SELECT sort_order FROM sector_orders_usa ORDER BY sort_order", Integer.class))
                .containsExactly(1, 2, 3, 4);
    }

    @Test
    void removesTheOrderWithAnEmptyList() throws Exception {
        replace(1, "us", "{\"sectorIds\":[2,1]}").andExpect(status().isOk());

        replace(1, "us", "{\"sectorIds\":[]}").andExpect(status().isOk());

        mvc.perform(get(URL, 1, "us")).andExpect(jsonPath("$.sectorIds", empty()));
    }

    @Test
    void keepsUsersAndMarketsApart() throws Exception {
        replace(1, "india", "{\"sectorIds\":[3,1]}").andExpect(status().isOk());

        mvc.perform(get(URL, 1, "India")).andExpect(jsonPath("$.sectorIds", contains(3, 1)));
        mvc.perform(get(URL, 1, "us")).andExpect(jsonPath("$.sectorIds", empty()));
        mvc.perform(get(URL, 2, "india")).andExpect(jsonPath("$.sectorIds", empty()));
    }

    @Test
    void rejectsBadRequestsAndKeepsTheSavedOrder() throws Exception {
        replace(1, "us", "{\"sectorIds\":[2,1]}").andExpect(status().isOk());

        for (String body : new String[] {
                "{}", "{\"sectorIds\":[1,1]}", "{\"sectorIds\":[0]}", "{\"sectorIds\":[null]}"}) {
            replace(1, "us", body).andExpect(status().isBadRequest());
        }
        mvc.perform(get(URL, 1, "japan")).andExpect(status().isBadRequest());

        mvc.perform(get(URL, 1, "us")).andExpect(jsonPath("$.sectorIds", contains(2, 1)));
    }
}
