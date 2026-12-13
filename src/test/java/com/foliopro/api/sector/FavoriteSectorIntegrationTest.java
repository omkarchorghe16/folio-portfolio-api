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

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FavoriteSectorIntegrationTest {
    private static final String LIST_URL = "/api/v1/users/{userId}/favorite-sectors/{market}";
    private static final String SECTOR_URL = LIST_URL + "/{sectorId}";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        jdbc.update("DELETE FROM favorite_sectors_usa");
        jdbc.update("DELETE FROM favorite_sectors_india");
    }

    private void setFavorite(long userId, String market, int sectorId, boolean isFavorite) throws Exception {
        mvc.perform(put(SECTOR_URL, userId, market, sectorId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isFavorite\":" + isFavorite + "}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void savesFavoritesOnceAndRemovesThem() throws Exception {
        setFavorite(1, "us", 9, true);
        setFavorite(1, "us", 4, true);
        setFavorite(1, "us", 4, true);

        mvc.perform(get(LIST_URL, 1, "us")).andExpect(status().isOk())
                .andExpect(jsonPath("$.market").value("US"))
                .andExpect(jsonPath("$.sectorIds", contains(4, 9)));

        setFavorite(1, "us", 4, false);
        setFavorite(1, "us", 4, false);

        mvc.perform(get(LIST_URL, 1, "us")).andExpect(jsonPath("$.sectorIds", contains(9)));
    }

    @Test
    void keepsUsersAndMarketsApart() throws Exception {
        setFavorite(1, "india", 3, true);

        mvc.perform(get(LIST_URL, 1, "India")).andExpect(jsonPath("$.sectorIds", contains(3)));
        mvc.perform(get(LIST_URL, 1, "us")).andExpect(jsonPath("$.sectorIds", empty()));
        mvc.perform(get(LIST_URL, 2, "india")).andExpect(jsonPath("$.sectorIds", empty()));
    }

    @Test
    void rejectsAnUnknownMarketOrAMissingValue() throws Exception {
        mvc.perform(get(LIST_URL, 1, "japan")).andExpect(status().isBadRequest());
        mvc.perform(put(SECTOR_URL, 1, "us", 4).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }
}
