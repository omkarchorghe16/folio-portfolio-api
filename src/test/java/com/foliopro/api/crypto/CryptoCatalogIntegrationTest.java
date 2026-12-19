package com.foliopro.api.crypto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CryptoCatalogIntegrationTest {
    private static final String BASE = "/api/v1/crypto-catalog";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        jdbc.update("DELETE FROM crypto_category_members");
        jdbc.update("DELETE FROM crypto_coins");
        jdbc.update("DELETE FROM crypto_categories");
        jdbc.update("DELETE FROM crypto_user_seeded");
    }

    private long id(String json) {
        return ((Number) com.jayway.jsonpath.JsonPath.read(json, "$.id")).longValue();
    }

    private long category(long userId, String name) throws Exception {
        return id(mvc.perform(post(BASE + "/categories").param("userId", "" + userId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    private long coin(long userId, String symbol, long... categoryIds) throws Exception {
        StringBuilder ids = new StringBuilder();
        for (long c : categoryIds) {
            ids.append(ids.length() == 0 ? "" : ",").append(c);
        }
        return id(mvc.perform(post(BASE + "/coins").param("userId", "" + userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"symbol\":\"" + symbol + "\",\"name\":\"" + symbol + " coin\",\"categoryIds\":[" + ids + "]}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    @Test
    void addsGroupsAndCoinsInOrderAndKeepsACoinInSeveralGroups() throws Exception {
        long layer1 = category(1, "Layer 1");
        long defi = category(1, "DeFi");
        long btc = coin(1, "btc", layer1);
        long eth = coin(1, "ETH", layer1, defi);

        mvc.perform(get(BASE).param("userId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories[*].name", contains("Layer 1", "DeFi")))
                .andExpect(jsonPath("$.categories[0].coinIds", contains((int) btc, (int) eth)))
                .andExpect(jsonPath("$.categories[1].coinIds", contains((int) eth)))
                .andExpect(jsonPath("$.coins[*].symbol", contains("BTC", "ETH")));
    }

    @Test
    void rejectsADuplicateGroupAndACoinWithoutGroups() throws Exception {
        category(1, "Meme coins");
        mvc.perform(post(BASE + "/categories").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"meme COINS\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post(BASE + "/coins").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"symbol\":\"DOGE\",\"categoryIds\":[]}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(BASE + "/coins").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"symbol\":\"not valid!\",\"categoryIds\":[1]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reordersGroupsAndCoinsAndRefusesAListThatIsNotEveryId() throws Exception {
        long a = category(1, "A");
        long b = category(1, "B");
        long x = coin(1, "XRP", a);
        long y = coin(1, "XLM", a);

        mvc.perform(put(BASE + "/category-order").contentType(MediaType.APPLICATION_JSON)
                .content("{\"categoryIds\":[" + b + "," + a + "]}")).andExpect(status().isNoContent());
        mvc.perform(put(BASE + "/categories/" + a + "/coin-order").contentType(MediaType.APPLICATION_JSON)
                .content("{\"coinIds\":[" + y + "," + x + "]}")).andExpect(status().isNoContent());
        mvc.perform(put(BASE + "/categories/" + a + "/coin-order").contentType(MediaType.APPLICATION_JSON)
                .content("{\"coinIds\":[" + y + "]}")).andExpect(status().isBadRequest());

        mvc.perform(get(BASE))
                .andExpect(jsonPath("$.categories[*].name", contains("B", "A")))
                .andExpect(jsonPath("$.categories[1].coinIds", contains((int) y, (int) x)));
    }

    @Test
    void savesFavoritesPerUserAndHidesOtherUsersData() throws Exception {
        long mine = category(1, "Mine");
        long coin = coin(1, "SOL", mine);
        long other = category(2, "Other");

        mvc.perform(put(BASE + "/coin-favorites/" + coin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"isFavorite\":true}")).andExpect(status().isNoContent());
        mvc.perform(put(BASE + "/category-favorites/" + mine).contentType(MediaType.APPLICATION_JSON)
                .content("{\"isFavorite\":true}")).andExpect(status().isNoContent());

        mvc.perform(get(BASE).param("userId", "1"))
                .andExpect(jsonPath("$.coins[0].favorite", is(true)))
                .andExpect(jsonPath("$.categories[0].favorite", is(true)));
        mvc.perform(get(BASE).param("userId", "2"))
                .andExpect(jsonPath("$.categories[*].name", contains("Other")))
                .andExpect(jsonPath("$.coins", hasSize(0)));
        // Another user's ids are not found.
        mvc.perform(put(BASE + "/coin-favorites/" + coin).param("userId", "2").contentType(MediaType.APPLICATION_JSON)
                .content("{\"isFavorite\":false}")).andExpect(status().isNotFound());
        mvc.perform(delete(BASE + "/categories/" + other)).andExpect(status().isNotFound());
    }

    @Test
    void removesACoinFromAGroupAndDeletesGroupsAndCoins() throws Exception {
        long a = category(1, "A");
        long b = category(1, "B");
        long c1 = coin(1, "ADA", a, b);
        long c2 = coin(1, "DOT", a);

        mvc.perform(delete(BASE + "/categories/" + a + "/coins/" + c1)).andExpect(status().isNoContent());
        mvc.perform(get(BASE)).andExpect(jsonPath("$.categories[0].coinIds", contains((int) c2)))
                .andExpect(jsonPath("$.categories[1].coinIds", contains((int) c1)));

        mvc.perform(delete(BASE + "/coins/" + c2)).andExpect(status().isNoContent());
        mvc.perform(delete(BASE + "/categories/" + b)).andExpect(status().isNoContent());
        mvc.perform(get(BASE)).andExpect(jsonPath("$.categories", hasSize(1)))
                .andExpect(jsonPath("$.coins[*].symbol", contains("ADA")));
    }

    @Test
    void givesANewAccountTheOwnersListOnceAndKeepsItItsOwn() throws Exception {
        long layer1 = category(1, "Layer 1");
        coin(1, "BTC", layer1);
        coin(1, "ETH", layer1);
        mvc.perform(put(BASE + "/coin-favorites/" + jdbc.queryForObject("SELECT id FROM crypto_coins WHERE symbol = 'BTC'", Long.class))
                .param("userId", "1").contentType(MediaType.APPLICATION_JSON).content("{\"isFavorite\":true}"))
                .andExpect(status().isNoContent());

        mvc.perform(get(BASE).param("userId", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories[*].name", contains("Layer 1")))
                .andExpect(jsonPath("$.categories[0].coinIds", hasSize(2)))
                .andExpect(jsonPath("$.coins[*].symbol", contains("BTC", "ETH")))
                .andExpect(jsonPath("$.coins[*].favorite", everyItem(is(false))));

        // The copy is the account's own: the owner's rows are different rows, and emptying it does not refill it.
        Long own = jdbc.queryForObject("SELECT id FROM crypto_categories WHERE user_id = 7", Long.class);
        mvc.perform(delete(BASE + "/categories/" + own).param("userId", "7")).andExpect(status().isNoContent());
        jdbc.update("DELETE FROM crypto_coins WHERE user_id = 7");
        mvc.perform(get(BASE).param("userId", "7"))
                .andExpect(jsonPath("$.categories", hasSize(0)))
                .andExpect(jsonPath("$.coins", hasSize(0)));
        mvc.perform(get(BASE).param("userId", "1")).andExpect(jsonPath("$.categories", hasSize(1)));
    }
}
