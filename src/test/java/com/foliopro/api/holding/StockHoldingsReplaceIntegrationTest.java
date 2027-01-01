package com.foliopro.api.holding;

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

import java.util.Arrays;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StockHoldingsReplaceIntegrationTest {
    private static final String HOLDINGS = "/api/v1/users/{userId}/stock-holdings/{market}";
    private static final String ROW = """
            {"symbol":"%s","name":"Company","assetType":"STOCK","quantity":2,"averageCost":50}""";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        jdbc.update("DELETE FROM stock_sales");
        jdbc.update("DELETE FROM stock_holdings_usa");
        jdbc.update("DELETE FROM stock_holdings_india");
    }

    private void hold(long userId, String market, String symbol) throws Exception {
        mvc.perform(post(HOLDINGS, userId, market).contentType(MediaType.APPLICATION_JSON).content("""
                {"symbol":"%s","name":"Old name","assetType":"STOCK","quantity":10,"averageCost":100,"sector":"Tech"}"""
                .formatted(symbol))).andExpect(status().isCreated());
    }

    private ResultActions replace(String market, boolean confirmed, String... symbols) throws Exception {
        String rows = String.join(",", Arrays.stream(symbols).map(ROW::formatted).toList());
        return mvc.perform(put(HOLDINGS, 1, market).contentType(MediaType.APPLICATION_JSON)
                .content("{\"holdings\":[" + rows + "],\"replaceExisting\":" + confirmed + "}"));
    }

    private ResultActions symbols(long userId, String market, String... expected) throws Exception {
        return mvc.perform(get(HOLDINGS, userId, market)).andExpect(jsonPath("$[*].symbol", contains(expected)));
    }

    @Test
    void savesAListWhenThereAreNoHoldings() throws Exception {
        replace("India", false, "tcs.ns", "INFY").andExpect(status().isOk())
                .andExpect(jsonPath("$[*].symbol", contains("INFY", "TCS")));
        symbols(1, "India", "INFY", "TCS");
    }

    @Test
    void replacesOnlyAfterAConfirmationAndOnlyThisPersonsHoldingsOfTheMarket() throws Exception {
        hold(1, "US", "OLD");
        hold(1, "US", "KEPT");
        hold(1, "India", "TCS");
        hold(2, "US", "OTHER");
        jdbc.update("""
                INSERT INTO stock_sales (user_id, country, symbol, name, asset_type, sale_date, quantity, average_cost, amount,
                  created_at, updated_at)
                VALUES (1, 'US', 'SOLD', 'Sold Inc', 'STOCK', '2026-01-05', 1, 10, 20, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)""");

        replace("US", false, "KEPT").andExpect(status().isConflict());
        symbols(1, "US", "KEPT", "OLD");

        replace("US", true, "NEW", "KEPT").andExpect(status().isOk());
        symbols(1, "US", "KEPT", "NEW").andExpect(jsonPath("$[0].quantity").value(2))
                .andExpect(jsonPath("$[0].sector").value("Tech"))
                .andExpect(jsonPath("$[1].sector").doesNotExist());
        symbols(1, "India", "TCS");
        symbols(2, "US", "OTHER");
        mvc.perform(get("/api/v1/users/1/stock-sales/US")).andExpect(jsonPath("$[0].symbol").value("SOLD"));
    }

    @Test
    void oneWrongRowChangesNothing() throws Exception {
        hold(1, "US", "OLD");
        replace("US", true, "NEW", "new").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("NEW is in the list more than once")));
        replace("US", true, "NEW", "NOT A SYMBOL").andExpect(status().isBadRequest());
        replace("US", true).andExpect(status().isBadRequest());
        symbols(1, "US", "OLD");
    }
}
