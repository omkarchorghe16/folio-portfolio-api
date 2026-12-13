package com.foliopro.api.mutualfund;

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

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MutualFundPreferenceIntegrationTest {
    private static final String USER = "/api/v1/users/{userId}";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        jdbc.update("DELETE FROM mutual_fund_favorites");
        jdbc.update("DELETE FROM mutual_fund_orders");
    }

    private ResultActions putJson(String path, String body, Object... variables) throws Exception {
        return mvc.perform(put(USER + path, variables).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void startsEmpty() throws Exception {
        mvc.perform(get(USER + "/mutual-fund-preferences", 1)).andExpect(status().isOk())
                .andExpect(jsonPath("$.favoriteFunds", empty()))
                .andExpect(jsonPath("$.categoryOrder", empty()));
    }

    @Test
    void marksFundAndCategoryFavoritesSeparatelyAndRepeatingChangesNothing() throws Exception {
        putJson("/favorite-mutual-funds/{code}", "{\"isFavorite\":true}", 1, "122639").andExpect(status().isNoContent());
        putJson("/favorite-mutual-funds/{code}", "{\"isFavorite\":true}", 1, "122639").andExpect(status().isNoContent());
        putJson("/favorite-mutual-funds/{code}", "{\"isFavorite\":true}", 1, "119551").andExpect(status().isNoContent());
        putJson("/favorite-mutual-fund-categories/{key}", "{\"isFavorite\":true}", 1, "equity-flexi-cap")
                .andExpect(status().isNoContent());
        putJson("/favorite-mutual-funds/{code}", "{\"isFavorite\":true}", 2, "100001").andExpect(status().isNoContent());

        mvc.perform(get(USER + "/mutual-fund-preferences", 1))
                .andExpect(jsonPath("$.favoriteFunds", contains("119551", "122639")))
                .andExpect(jsonPath("$.favoriteCategories", contains("equity-flexi-cap")));

        putJson("/favorite-mutual-funds/{code}", "{\"isFavorite\":false}", 1, "122639").andExpect(status().isNoContent());
        mvc.perform(get(USER + "/mutual-fund-preferences", 1)).andExpect(jsonPath("$.favoriteFunds", contains("119551")));
    }

    @Test
    void savesTheCategoryOrderAndEachCategorysFundOrder() throws Exception {
        putJson("/mutual-fund-order/categories", "{\"categoryKeys\":[\"debt-liquid\",\"equity-flexi-cap\"]}", 1)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryOrder", contains("debt-liquid", "equity-flexi-cap")));
        putJson("/mutual-fund-order/categories/{key}", "{\"schemeCodes\":[\"2\",\"1\"]}", 1, "equity-flexi-cap")
                .andExpect(status().isOk());
        putJson("/mutual-fund-order/categories", "{\"categoryKeys\":[\"equity-flexi-cap\"]}", 1).andExpect(status().isOk());

        mvc.perform(get(USER + "/mutual-fund-preferences", 1))
                .andExpect(jsonPath("$.categoryOrder", contains("equity-flexi-cap")))
                .andExpect(jsonPath("$.fundOrders.equity-flexi-cap", contains("2", "1")));
    }

    @Test
    void rejectsRepeatsAndBadKeys() throws Exception {
        putJson("/mutual-fund-order/categories", "{\"categoryKeys\":[\"a\",\"a\"]}", 1).andExpect(status().isBadRequest());
        putJson("/mutual-fund-order/categories", "{\"categoryKeys\":[\"Equity Fund\"]}", 1).andExpect(status().isBadRequest());
        putJson("/favorite-mutual-fund-categories/{key}", "{\"isFavorite\":true}", 1, "BAD_KEY")
                .andExpect(status().isBadRequest());
        putJson("/favorite-mutual-funds/{code}", "{}", 1, "122639").andExpect(status().isBadRequest());
    }
}
