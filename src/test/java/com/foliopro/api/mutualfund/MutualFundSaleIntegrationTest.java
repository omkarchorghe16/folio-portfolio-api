package com.foliopro.api.mutualfund;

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
import static org.hamcrest.Matchers.empty;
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
class MutualFundSaleIntegrationTest {
    private static final String SALES = "/api/v1/users/{userId}/mutual-fund-sales";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        jdbc.update("DELETE FROM mutual_fund_sales");
        jdbc.update("DELETE FROM mutual_fund_purchases");
    }

    private ResultActions sell(long userId, String date, String units, String amount) throws Exception {
        return mvc.perform(post(SALES, userId).contentType(MediaType.APPLICATION_JSON).content("""
                {"schemeCode":"100001","fundName":" Sample Flexi Cap ","planType":"REGULAR","saleDate":%s,
                 "units":%s,"amount":%s}""".formatted(date, units, amount)));
    }

    private long onlyId() {
        return jdbc.queryForObject("SELECT id FROM mutual_fund_sales", Long.class);
    }

    @Test
    void keepsEverySaleNewestFirstAndPerUser() throws Exception {
        sell(1, "\"2026-01-05\"", "52.1234", "6000.50").andExpect(status().isCreated())
                .andExpect(jsonPath("$.fundName").value("Sample Flexi Cap"))
                .andExpect(jsonPath("$.planType").value("REGULAR"))
                .andExpect(jsonPath("$.units").value(52.1234))
                .andExpect(jsonPath("$.amount").value(6000.50));
        sell(1, "\"2026-02-05\"", "1", "100").andExpect(status().isCreated());
        sell(2, "\"2026-03-05\"", "1", "100").andExpect(status().isCreated());

        mvc.perform(get(SALES, 1)).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].saleDate", contains("2026-02-05", "2026-01-05")));
    }

    @Test
    void leavesThePurchasesOfTheFundAsTheyAre() throws Exception {
        mvc.perform(post("/api/v1/users/{userId}/mutual-fund-purchases", 1).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"schemeCode":"100001","fundName":"Sample","planType":"REGULAR","amount":5000,"units":100}"""))
                .andExpect(status().isCreated());
        sell(1, "\"2026-01-05\"", "100", "6000").andExpect(status().isCreated());

        mvc.perform(get("/api/v1/users/{userId}/mutual-fund-purchases", 1))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].units").value(100));
    }

    @Test
    void changesAndUndoesOnlyTheUsersOwnSale() throws Exception {
        sell(1, "\"2026-01-05\"", "50", "5000");
        String change = "{\"saleDate\":\"2026-01-06\",\"units\":40,\"amount\":4100}";

        mvc.perform(put(SALES + "/{id}", 2, onlyId()).contentType(MediaType.APPLICATION_JSON).content(change))
                .andExpect(status().isNotFound());
        mvc.perform(put(SALES + "/{id}", 1, onlyId()).contentType(MediaType.APPLICATION_JSON).content(change))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saleDate").value("2026-01-06"))
                .andExpect(jsonPath("$.units").value(40))
                .andExpect(jsonPath("$.amount").value(4100))
                .andExpect(jsonPath("$.schemeCode").value("100001"));

        mvc.perform(delete(SALES + "/{id}", 2, onlyId())).andExpect(status().isNotFound());
        mvc.perform(delete(SALES + "/{id}", 1, onlyId())).andExpect(status().isNoContent());
        mvc.perform(get(SALES, 1)).andExpect(jsonPath("$", empty()));
    }

    @Test
    void refusesMissingZeroAndFutureValues() throws Exception {
        String day = "\"2026-01-05\"";
        sell(1, "null", "1", "100").andExpect(status().isBadRequest());
        sell(1, day, "null", "100").andExpect(status().isBadRequest());
        sell(1, day, "0", "100").andExpect(status().isBadRequest());
        sell(1, day, "1", "null").andExpect(status().isBadRequest());
        sell(1, day, "1", "0").andExpect(status().isBadRequest());
        sell(1, "\"" + LocalDate.now().plusDays(5) + "\"", "1", "100").andExpect(status().isBadRequest());
    }
}
