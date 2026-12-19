package com.foliopro.api.watchlist;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WatchlistOrderIntegrationTest {
    private static final long USER = 61;

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper mapper;

    @Test
    void listsWatchlistsInTheSavedOrderAndKeepsTheNewestLast() throws Exception {
        long first = create("Order one", "India");
        long second = create("Order two", "India");
        long third = create("Order three", "India");

        saveOrder("india", USER, "[" + third + "," + first + "," + second + "]").andExpect(status().isNoContent());
        assertThat(myOrder("India")).containsExactly(third, first, second);

        long fourth = create("Order four", "India");
        assertThat(myOrder("India")).containsExactly(third, first, second, fourth);

        saveOrder("india", USER, "[" + fourth + "," + third + "]").andExpect(status().isNoContent());
        assertThat(myOrder("India")).containsExactly(fourth, third, first, second);
    }

    @Test
    void rejectsAnotherUsersWatchlistAndARepeatedOne() throws Exception {
        long mine = create("Order mine", "US");

        saveOrder("us", USER + 1, "[" + mine + "]").andExpect(status().isNotFound());
        saveOrder("india", USER, "[" + mine + "]").andExpect(status().isNotFound());
        saveOrder("us", USER, "[" + mine + "," + mine + "]").andExpect(status().isBadRequest());
        saveOrder("us", USER, "[]").andExpect(status().isNoContent());
    }

    private org.springframework.test.web.servlet.ResultActions saveOrder(String market, long userId, String ids)
            throws Exception {
        return mvc.perform(put("/api/v1/watchlists/" + market + "/order?userId=" + userId)
                .contentType(MediaType.APPLICATION_JSON).content("{\"watchlistIds\":" + ids + "}"));
    }

    private long create(String name, String market) throws Exception {
        String response = mvc.perform(post("/api/v1/watchlists").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"market\":\"" + market + "\",\"userId\":" + USER + "}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(response).get("id").asLong();
    }

    /** The IDs of this test's user in the order GET /watchlists lists them. */
    private List<Long> myOrder(String market) throws Exception {
        String response = mvc.perform(get("/api/v1/watchlists?market=" + market + "&userId=" + USER))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<Long> ids = new ArrayList<>();
        for (JsonNode watchlist : mapper.readTree(response)) {
            if (watchlist.get("userId").asLong() == USER) {
                ids.add(watchlist.get("id").asLong());
            }
        }
        return ids;
    }
}
