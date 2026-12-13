package com.foliopro.api.ipo;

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
class IpoPreferenceIntegrationTest {
    private static final String FAVORITES = "/api/v1/users/{userId}/favorite-ipos/{market}";
    private static final String ORDER = "/api/v1/users/{userId}/ipo-order/{market}";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        jdbc.update("DELETE FROM favorite_ipos");
        jdbc.update("DELETE FROM ipo_orders");
    }

    private ResultActions favorite(long userId, String market, String ipoId, boolean isFavorite) throws Exception {
        return mvc.perform(put(FAVORITES + "/{ipoId}", userId, market, ipoId)
                .contentType(MediaType.APPLICATION_JSON).content("{\"isFavorite\":" + isFavorite + "}"));
    }

    private ResultActions replace(long userId, String market, String body) throws Exception {
        return mvc.perform(put(ORDER, userId, market).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void marksAndUnmarksFavoritesAndRepeatingChangesNothing() throws Exception {
        favorite(1, "us", "RACV", true).andExpect(status().isNoContent());
        favorite(1, "us", "RACV", true).andExpect(status().isNoContent());
        favorite(1, "us", "FBLLU", true).andExpect(status().isNoContent());

        mvc.perform(get(FAVORITES, 1, "us")).andExpect(status().isOk())
                .andExpect(jsonPath("$.market").value("US"))
                .andExpect(jsonPath("$.ipoIds", contains("FBLLU", "RACV")));

        favorite(1, "us", "RACV", false).andExpect(status().isNoContent());
        favorite(1, "us", "RACV", false).andExpect(status().isNoContent());

        mvc.perform(get(FAVORITES, 1, "USA")).andExpect(jsonPath("$.ipoIds", contains("FBLLU")));
    }

    @Test
    void keepsFavoritesOfUsersAndMarketsApart() throws Exception {
        favorite(1, "india", "cloud-interiors-limited-ipo", true).andExpect(status().isNoContent());

        mvc.perform(get(FAVORITES, 1, "India"))
                .andExpect(jsonPath("$.market").value("India"))
                .andExpect(jsonPath("$.ipoIds", contains("cloud-interiors-limited-ipo")));
        mvc.perform(get(FAVORITES, 1, "us")).andExpect(jsonPath("$.ipoIds", empty()));
        mvc.perform(get(FAVORITES, 2, "india")).andExpect(jsonPath("$.ipoIds", empty()));
    }

    @Test
    void rejectsABadFavoriteRequest() throws Exception {
        mvc.perform(put(FAVORITES + "/{ipoId}", 1, "us", "RACV")
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
        favorite(1, "us", "a b", true).andExpect(status().isBadRequest());
        favorite(1, "japan", "RACV", true).andExpect(status().isBadRequest());
        mvc.perform(get(FAVORITES, 1, "us")).andExpect(jsonPath("$.ipoIds", empty()));
    }

    @Test
    void savesTheOrderAndReplacesIt() throws Exception {
        replace(1, "us", "{\"ipoIds\":[\"B\",\"A\",\"C\"]}").andExpect(status().isOk());
        replace(1, "us", "{\"ipoIds\":[\"C\",\"B\",\"A\",\"D\"]}").andExpect(status().isOk())
                .andExpect(jsonPath("$.ipoIds", contains("C", "B", "A", "D")));

        mvc.perform(get(ORDER, 1, "us")).andExpect(status().isOk())
                .andExpect(jsonPath("$.market").value("US"))
                .andExpect(jsonPath("$.ipoIds", contains("C", "B", "A", "D")));
        assertThat(jdbc.queryForList("SELECT sort_order FROM ipo_orders ORDER BY sort_order", Integer.class))
                .containsExactly(1, 2, 3, 4);
    }

    @Test
    void removesTheOrderWithAnEmptyListAndKeepsMarketsApart() throws Exception {
        replace(1, "us", "{\"ipoIds\":[\"B\",\"A\"]}").andExpect(status().isOk());
        replace(1, "india", "{\"ipoIds\":[\"x-ipo\"]}").andExpect(status().isOk());

        replace(1, "us", "{\"ipoIds\":[]}").andExpect(status().isOk());

        mvc.perform(get(ORDER, 1, "us")).andExpect(jsonPath("$.ipoIds", empty()));
        mvc.perform(get(ORDER, 1, "india")).andExpect(jsonPath("$.ipoIds", contains("x-ipo")));
        mvc.perform(get(ORDER, 2, "india")).andExpect(jsonPath("$.ipoIds", empty()));
    }

    @Test
    void rejectsABadOrderAndKeepsTheSavedOne() throws Exception {
        replace(1, "us", "{\"ipoIds\":[\"B\",\"A\"]}").andExpect(status().isOk());

        for (String body : new String[] {
                "{}", "{\"ipoIds\":[\"A\",\"A\"]}", "{\"ipoIds\":[\"\"]}", "{\"ipoIds\":[\"a b\"]}", "{\"ipoIds\":[null]}"}) {
            replace(1, "us", body).andExpect(status().isBadRequest());
        }
        mvc.perform(get(ORDER, 1, "japan")).andExpect(status().isBadRequest());

        mvc.perform(get(ORDER, 1, "us")).andExpect(jsonPath("$.ipoIds", contains("B", "A")));
    }
}
