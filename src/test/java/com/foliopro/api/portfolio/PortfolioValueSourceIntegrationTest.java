package com.foliopro.api.portfolio;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
class PortfolioValueSourceIntegrationTest {
    private static final String URL = "/api/v1/users/77/portfolio-value-sources/";

    @Autowired MockMvc mvc;

    @Test
    void remembersTheChoicePerCountryAndAssetType() throws Exception {
        mvc.perform(get(URL + "US")).andExpect(status().isOk()).andExpect(jsonPath("$.manualAssetTypes", empty()));

        choose("US/STOCKS", true);
        choose("US/STOCKS", true);
        mvc.perform(get(URL + "US")).andExpect(jsonPath("$.manualAssetTypes", contains("STOCKS")));
        mvc.perform(get(URL + "India")).andExpect(jsonPath("$.manualAssetTypes", empty()));

        choose("US/STOCKS", false);
        mvc.perform(get(URL + "US")).andExpect(jsonPath("$.manualAssetTypes", empty()));
    }

    @Test
    void remembersTheChoiceForMutualFunds() throws Exception {
        choose("India/MUTUAL_FUNDS", true);
        mvc.perform(get(URL + "India")).andExpect(jsonPath("$.manualAssetTypes", contains("MUTUAL_FUNDS")));

        choose("India/MUTUAL_FUNDS", false);
        mvc.perform(get(URL + "India")).andExpect(jsonPath("$.manualAssetTypes", empty()));
    }

    @Test
    void rejectsAnAssetTypeWithoutHoldings() throws Exception {
        mvc.perform(put(URL + "US/LAND").contentType(MediaType.APPLICATION_JSON).content("{\"manual\":true}"))
                .andExpect(status().isBadRequest());
    }

    private void choose(String path, boolean isManual) throws Exception {
        mvc.perform(put(URL + path).contentType(MediaType.APPLICATION_JSON).content("{\"manual\":" + isManual + "}"))
                .andExpect(status().isOk());
    }
}
