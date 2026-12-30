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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MutualFundPurchaseIntegrationTest {
    private static final String PURCHASES = "/api/v1/users/{userId}/mutual-fund-purchases";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        jdbc.update("DELETE FROM mutual_fund_purchases");
    }

    private ResultActions add(long userId, String date, String amount, String units) throws Exception {
        return mvc.perform(post(PURCHASES, userId).contentType(MediaType.APPLICATION_JSON).content("""
                {"schemeCode":"100001","fundName":" Sample Flexi Cap ","planType":"DIRECT","purchaseDate":"%s",
                 "amount":%s,"units":%s}""".formatted(date, amount, units)));
    }

    private long onlyId() {
        return jdbc.queryForObject("SELECT id FROM mutual_fund_purchases", Long.class);
    }

    @Test
    void keepsEveryPurchaseOfAFundNewestFirstAndPerUser() throws Exception {
        mvc.perform(get(PURCHASES, 1)).andExpect(status().isOk()).andExpect(jsonPath("$", empty()));

        add(1, "2026-01-05", "5000", "52.1234").andExpect(status().isCreated())
                .andExpect(jsonPath("$.fundName").value("Sample Flexi Cap"))
                .andExpect(jsonPath("$.units").value(52.1234));
        add(1, "2026-02-05", "2500.50", "null").andExpect(status().isCreated())
                .andExpect(jsonPath("$.units").doesNotExist());
        add(2, "2026-03-05", "900", "null").andExpect(status().isCreated());

        mvc.perform(get(PURCHASES, 1))
                .andExpect(jsonPath("$[*].purchaseDate", contains("2026-02-05", "2026-01-05")));
    }

    @Test
    void changesAndRemovesOnlyTheUsersOwnPurchase() throws Exception {
        add(1, "2026-01-05", "5000", "50");
        String change = "{\"planType\":\"REGULAR\",\"purchaseDate\":\"2026-01-06\",\"amount\":6000}";

        mvc.perform(put(PURCHASES + "/{id}", 2, onlyId()).contentType(MediaType.APPLICATION_JSON).content(change))
                .andExpect(status().isNotFound());
        mvc.perform(put(PURCHASES + "/{id}", 1, onlyId()).contentType(MediaType.APPLICATION_JSON).content(change))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.planType").value("REGULAR"))
                .andExpect(jsonPath("$.amount").value(6000))
                .andExpect(jsonPath("$.units").doesNotExist());

        mvc.perform(delete(PURCHASES + "/{id}", 2, onlyId())).andExpect(status().isNotFound());
        mvc.perform(delete(PURCHASES + "/{id}", 1, onlyId())).andExpect(status().isNoContent());
        mvc.perform(get(PURCHASES, 1)).andExpect(jsonPath("$", empty()));
    }

    @Test
    void refusesMissingZeroAndFutureValues() throws Exception {
        add(1, "2026-01-05", "0", "null").andExpect(status().isBadRequest());
        add(1, "2026-01-05", "null", "10").andExpect(status().isBadRequest());
        add(1, "2026-01-05", "100", "0").andExpect(status().isBadRequest());
        add(1, LocalDate.now().plusDays(5).toString(), "100", "null").andExpect(status().isBadRequest());
    }

    private ResultActions send(String values) throws Exception {
        return mvc.perform(post(PURCHASES, 1).contentType(MediaType.APPLICATION_JSON).content("""
                {"schemeCode":"100001","fundName":"Sample","planType":"DIRECT",%s}""".formatted(values)));
    }

    @Test
    void keepsASipWithOrWithoutItsTotalsAndEntriesWithoutADateLast() throws Exception {
        send("\"amount\":900,\"units\":9").andExpect(status().isCreated())
                .andExpect(jsonPath("$.purchaseDate").doesNotExist())
                .andExpect(jsonPath("$.investmentType").doesNotExist());
        send("\"investmentType\":\"SIP\",\"purchaseDate\":\"2024-01-05\",\"sipAmount\":5000")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sipAmount").value(5000))
                .andExpect(jsonPath("$.amount").doesNotExist());
        send("""
                "investmentType":"SIP","purchaseDate":"2025-01-05","sipAmount":5000,"sipEndDate":"2026-02-05",
                "amount":60000,"units":700.5,"totalsDate":"2026-01-31\"""").andExpect(status().isCreated());

        mvc.perform(get(PURCHASES, 1))
                .andExpect(jsonPath("$[0].totalsDate").value("2026-01-31"))
                .andExpect(jsonPath("$[0].sipEndDate").value("2026-02-05"))
                .andExpect(jsonPath("$[1].purchaseDate").value("2024-01-05"))
                .andExpect(jsonPath("$[2].amount").value(900));
    }

    @Test
    void refusesValuesThatDoNotFitTogether() throws Exception {
        String sip = "\"investmentType\":\"SIP\",\"purchaseDate\":\"2025-01-05\"";
        for (String values : new String[] {
                "\"units\":10",
                "\"amount\":100,\"sipAmount\":5000",
                sip,
                sip + ",\"sipAmount\":5000,\"amount\":60000",
                sip + ",\"sipAmount\":5000,\"totalsDate\":\"2026-01-05\"",
                sip + ",\"sipAmount\":5000,\"sipEndDate\":\"2024-12-05\"",
                "\"investmentType\":\"MONTHLY\",\"amount\":100"}) {
            send(values).andExpect(status().isBadRequest());
        }
    }
}
