package com.foliopro.api.watchlist;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FavoriteStockAndErrorIntegrationTest {
    private static final String FAVORITE = "{\"isFavorite\":true}";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper mapper;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void starsAStockInEveryWatchlistOfItsOwner() throws Exception {
        long first = createWatchlistWithStock("Favorites one", 41);
        long second = createWatchlistWithStock("Favorites two", 41);
        long otherUsers = createWatchlistWithStock("Favorites other", 42);

        mvc.perform(put("/api/v1/watchlists/us/favorite-symbols/zzfav?userId=41")
                        .contentType(MediaType.APPLICATION_JSON).content(FAVORITE))
                .andExpect(status().isNoContent());

        assertEquals(1, favorites(first));
        assertEquals(1, favorites(second));
        assertEquals(0, favorites(otherUsers));
    }

    @Test
    void answersNotFoundForAStockInNoWatchlist() throws Exception {
        mvc.perform(put("/api/v1/watchlists/india/favorite-symbols/NOSUCH?userId=41")
                        .contentType(MediaType.APPLICATION_JSON).content(FAVORITE))
                .andExpect(status().isNotFound());
    }

    @Test
    void answersNotFoundForAnUnknownPath() throws Exception {
        mvc.perform(get("/api/v1/does-not-exist")).andExpect(status().isNotFound());
    }

    @Test
    void answersMethodNotAllowedForAWrongMethod() throws Exception {
        mvc.perform(put("/api/v1/watchlists")).andExpect(status().isMethodNotAllowed());
    }

    private long createWatchlistWithStock(String name, long userId) throws Exception {
        String response = mvc.perform(post("/api/v1/watchlists").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"market\":\"US\",\"userId\":" + userId + "}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(response).get("id").asLong();
        mvc.perform(post("/api/v1/watchlists/" + id + "/items").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"symbol\":\"ZZFAV\"}]}"))
                .andExpect(status().isOk());
        return id;
    }

    private int favorites(long watchlistId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM watchlist_items_usa WHERE watchlist_id = ? AND is_favorite = TRUE",
                Integer.class, watchlistId);
    }
}
