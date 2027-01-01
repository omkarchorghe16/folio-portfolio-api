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

import java.time.LocalDate;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StockSaleIntegrationTest {
    private static final String SALES = "/api/v1/users/{userId}/stock-sales/{market}";
    private static final String HOLDINGS = "/api/v1/users/{userId}/stock-holdings/{market}";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        jdbc.update("DELETE FROM stock_sales");
        jdbc.update("DELETE FROM stock_holdings_usa");
        jdbc.update("DELETE FROM stock_holdings_india");
    }

    private long hold(String market, String quantity) throws Exception {
        mvc.perform(post(HOLDINGS, 1, market).contentType(MediaType.APPLICATION_JSON).content("""
                {"symbol":"TEST","name":"Test company","assetType":"ETF","quantity":%s,"averageCost":100,"sector":"Tech"}"""
                .formatted(quantity))).andExpect(status().isCreated());
        return onlyId("US".equals(market) ? "stock_holdings_usa" : "stock_holdings_india");
    }

    private ResultActions sell(long userId, String market, long holdingId, String day, String quantity) throws Exception {
        return mvc.perform(post(SALES, userId, market).contentType(MediaType.APPLICATION_JSON).content("""
                {"holdingId":%d,"saleDate":"%s","quantity":%s,"amount":600}""".formatted(holdingId, day, quantity)));
    }

    private ResultActions change(long userId, String quantity) throws Exception {
        return mvc.perform(put(SALES + "/{id}", userId, "US", onlyId("stock_sales")).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"saleDate":"2026-01-06","boughtDate":"2025-01-06","quantity":%s,"amount":700}""".formatted(quantity)));
    }

    private long onlyId(String table) {
        return jdbc.queryForObject("SELECT id FROM " + table, Long.class);
    }

    private ResultActions holdings(String market) throws Exception {
        return mvc.perform(get(HOLDINGS, 1, market));
    }

    @Test
    void takesTheSharesOffTheHoldingAndKeepsItsAverageCost() throws Exception {
        long id = hold("US", "10");
        sell(1, "US", id, "2026-01-05", "4.5").andExpect(status().isCreated())
                .andExpect(jsonPath("$.symbol").value("TEST"))
                .andExpect(jsonPath("$.averageCost").value(100))
                .andExpect(jsonPath("$.amount").value(600))
                .andExpect(jsonPath("$.boughtDate").doesNotExist());
        sell(1, "US", id, "2026-02-05", "1");

        holdings("US").andExpect(jsonPath("$[0].quantity").value(4.5)).andExpect(jsonPath("$[0].averageCost").value(100));
        mvc.perform(get(SALES, 1, "US")).andExpect(jsonPath("$[*].saleDate", contains("2026-02-05", "2026-01-05")));
        mvc.perform(get(SALES, 1, "India")).andExpect(jsonPath("$", empty()));
        mvc.perform(get(SALES, 2, "US")).andExpect(jsonPath("$", empty()));
    }

    @Test
    void sellingEverythingRemovesTheHoldingAndRemovingTheSaleBringsItBack() throws Exception {
        sell(1, "India", hold("India", "10"), "2026-01-05", "10").andExpect(status().isCreated());
        holdings("India").andExpect(jsonPath("$", empty()));

        mvc.perform(delete(SALES + "/{id}", 2, "India", onlyId("stock_sales"))).andExpect(status().isNotFound());
        mvc.perform(delete(SALES + "/{id}", 1, "India", onlyId("stock_sales"))).andExpect(status().isNoContent());
        holdings("India").andExpect(jsonPath("$[0].quantity").value(10))
                .andExpect(jsonPath("$[0].averageCost").value(100))
                .andExpect(jsonPath("$[0].assetType").value("ETF"))
                .andExpect(jsonPath("$[0].sector").value("Tech"));
        mvc.perform(get(SALES, 1, "India")).andExpect(jsonPath("$", empty()));
    }

    @Test
    void removingASaleAveragesWithSharesBoughtSince() throws Exception {
        long id = hold("US", "10");
        sell(1, "US", id, "2026-01-05", "5");
        jdbc.update("UPDATE stock_holdings_usa SET quantity = 15, average_cost = 200");

        mvc.perform(delete(SALES + "/{id}", 1, "US", onlyId("stock_sales"))).andExpect(status().isNoContent());
        holdings("US").andExpect(jsonPath("$[0].quantity").value(20)).andExpect(jsonPath("$[0].averageCost").value(175));
    }

    @Test
    void changingASaleMovesOnlyTheDifference() throws Exception {
        sell(1, "US", hold("US", "10"), "2026-01-05", "4");

        change(2, "6").andExpect(status().isNotFound());
        change(1, "6").andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(6))
                .andExpect(jsonPath("$.boughtDate").value("2025-01-06"));
        holdings("US").andExpect(jsonPath("$[0].quantity").value(4));
        change(1, "1").andExpect(status().isOk());
        holdings("US").andExpect(jsonPath("$[0].quantity").value(9));
        change(1, "11").andExpect(status().isBadRequest());
        holdings("US").andExpect(jsonPath("$[0].quantity").value(9));
        change(1, "10").andExpect(status().isOk());
        holdings("US").andExpect(jsonPath("$", empty()));
    }

    @Test
    void refusesWhatCannotBeSold() throws Exception {
        long id = hold("US", "10");
        sell(1, "US", id, "2026-01-05", "10.1").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("You hold 10 shares of TEST")));
        sell(1, "US", id, "2026-01-05", "0").andExpect(status().isBadRequest());
        sell(1, "US", id, LocalDate.now().plusDays(5).toString(), "1").andExpect(status().isBadRequest());
        sell(2, "US", id, "2026-01-05", "1").andExpect(status().isNotFound());
        sell(1, "Mars", id, "2026-01-05", "1").andExpect(status().isBadRequest());
        jdbc.update("UPDATE stock_holdings_usa SET quantity = NULL");
        sell(1, "US", id, "2026-01-05", "1").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("Enter the quantity")));
    }

    private ResultActions buy(long userId, String market, long id, String quantity, String price) throws Exception {
        return mvc.perform(post(HOLDINGS + "/{id}/purchases", userId, market, id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantity\":%s,\"price\":%s}".formatted(quantity, price)));
    }

    @Test
    void buyingMoreKeepsOneHoldingWithTheAverageCostOfAllShares() throws Exception {
        for (String market : new String[]{"US", "India"}) {
            long id = hold(market, "10");
            buy(1, market, id, "5", "130").andExpect(status().isOk())
                    .andExpect(jsonPath("$.quantity").value(15)).andExpect(jsonPath("$.averageCost").value(110))
                    .andExpect(jsonPath("$.sector").value("Tech"));
            buy(1, market, id, "0.5", "100").andExpect(jsonPath("$.averageCost").value(109.677419));
            holdings(market).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].quantity").value(15.5));
        }
    }

    @Test
    void refusesWhatCannotBeBought() throws Exception {
        long id = hold("US", "10");
        buy(2, "US", id, "1", "100").andExpect(status().isNotFound());
        buy(1, "US", id, "0", "100").andExpect(status().isBadRequest());
        buy(1, "US", id, "1", "-1").andExpect(status().isBadRequest());
        buy(1, "US", id, "1", "null").andExpect(status().isBadRequest());
        holdings("US").andExpect(jsonPath("$[0].quantity").value(10));
        jdbc.update("UPDATE stock_holdings_usa SET quantity = NULL");
        buy(1, "US", id, "1", "100").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("Enter the quantity")));
    }
}
