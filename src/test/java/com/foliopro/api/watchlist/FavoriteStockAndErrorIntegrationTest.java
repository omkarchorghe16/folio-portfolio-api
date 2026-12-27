package com.foliopro.api.watchlist;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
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
    void keepsTheStarWhenTheStockMovesToAnotherListOrIsImported() throws Exception {
        long first = createWatchlistWithStock("Moved from", 43);
        mvc.perform(put("/api/v1/watchlists/us/favorite-symbols/ZZFAV?userId=43")
                        .contentType(MediaType.APPLICATION_JSON).content(FAVORITE))
                .andExpect(status().isNoContent());

        long second = createWatchlistWithStock("Moved to", 43);
        mvc.perform(delete("/api/v1/watchlists/us/" + first + "/items/ZZFAV?userId=43"))
                .andExpect(status().isNoContent());
        MockMultipartFile csv = new MockMultipartFile("file", "lists.csv", "text/csv",
                "Imported list\nZZFAV\nZZPLAIN\n".getBytes(StandardCharsets.UTF_8));
        mvc.perform(multipart("/api/v1/watchlists/import").file(csv).param("market", "US").param("userId", "43"))
                .andExpect(status().is2xxSuccessful());
        long otherUsers = createWatchlistWithStock("Not starred", 44);

        assertEquals(1, favorites(second));
        assertEquals(List.of("ZZFAV"), jdbc.queryForList("SELECT i.symbol FROM watchlist_items_usa i "
                + "JOIN watchlists_usa w ON w.id = i.watchlist_id "
                + "WHERE w.user_id = 43 AND w.name = 'Imported list' AND i.is_favorite = TRUE", String.class));
        assertEquals(0, favorites(otherUsers));
    }

    @Test
    void keepsTheStarOfAnIndiaStockInTheNextList() throws Exception {
        long first = createWatchlistWithStock("India one", 45, "India");
        mvc.perform(put("/api/v1/watchlists/india/favorite-symbols/ZZFAV?userId=45")
                        .contentType(MediaType.APPLICATION_JSON).content(FAVORITE))
                .andExpect(status().isNoContent());
        long second = createWatchlistWithStock("India two", 45, "India");

        assertEquals(List.of(first, second), jdbc.queryForList("SELECT watchlist_id FROM watchlist_items_india "
                + "WHERE watchlist_id IN (?, ?) AND is_favorite = TRUE ORDER BY watchlist_id", Long.class, first, second));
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
        return createWatchlistWithStock(name, userId, "US");
    }

    private long createWatchlistWithStock(String name, long userId, String market) throws Exception {
        String response = mvc.perform(post("/api/v1/watchlists").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"market\":\"" + market + "\",\"userId\":" + userId + "}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(response).get("id").asLong(0);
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
