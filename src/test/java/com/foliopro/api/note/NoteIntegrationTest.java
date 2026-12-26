package com.foliopro.api.note;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Calls without a token act for account 1; the owner rules for signed-in people are in UserScopeIntegrationTest. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NoteIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        jdbc.update("DELETE FROM user_notes");
    }

    private ResultActions create(String body) throws Exception {
        return mvc.perform(post("/api/v1/notes").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private long createdId(String text) throws Exception {
        String response = create("{\"title\":\"\",\"body\":\"" + text + "\",\"done\":false}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(response).get("id").asLong(0);
    }

    @Test
    void addsChangesListsAndDeletesANote() throws Exception {
        long first = createdId("milk");
        createdId("eggs");

        mvc.perform(put("/api/v1/notes/{id}", first).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"body\":\"[x] milk\",\"done\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.done").value(true));
        mvc.perform(get("/api/v1/notes")).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].body", contains("eggs", "[x] milk")));

        mvc.perform(delete("/api/v1/notes/{id}", first)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/notes")).andExpect(jsonPath("$[*].body", contains("eggs")));
    }

    @Test
    void keepsToDoListsApartFromNotes() throws Exception {
        long note = createdId("milk");
        create("{\"kind\":\"TODO\",\"title\":\"Today\",\"body\":\"call the bank\",\"done\":false}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.kind").value("TODO")).andExpect(jsonPath("$.title").value("Today"));
        long list = jdbc.queryForObject("SELECT id FROM user_notes WHERE kind = 'TODO'", Long.class);

        // A page loaded before there were kinds sends none.
        mvc.perform(put("/api/v1/notes/{id}", list).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Today\",\"body\":\"[x] call the bank\",\"done\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.kind").value("TODO"));

        assertThat(jdbc.queryForObject("SELECT kind FROM user_notes WHERE id = ?", String.class, note)).isEqualTo("NOTE");
        create("{\"kind\":\"OTHER\",\"title\":\"\",\"body\":\"a\",\"done\":false}").andExpect(status().isBadRequest());
    }

    @Test
    void neitherShowsNorChangesAnotherPersonsNote() throws Exception {
        jdbc.update("INSERT INTO user_notes (user_id, title, body, is_done, created_at, updated_at) "
                + "VALUES (2, '', 'theirs', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)");
        long theirs = jdbc.queryForObject("SELECT id FROM user_notes WHERE user_id = 2", Long.class);

        mvc.perform(get("/api/v1/notes")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(put("/api/v1/notes/{id}", theirs).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"\",\"body\":\"mine\",\"done\":false}")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/notes/{id}", theirs)).andExpect(status().isNotFound());

        assertThat(jdbc.queryForObject("SELECT body FROM user_notes WHERE id = ?", String.class, theirs))
                .isEqualTo("theirs");
    }

    @Test
    void rejectsAMissingOrOverlongText() throws Exception {
        create("{\"title\":\"\",\"done\":false}").andExpect(status().isBadRequest());
        create("{\"title\":\"\",\"body\":\"" + "a".repeat(20001) + "\",\"done\":false}")
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/notes")).andExpect(jsonPath("$.length()").value(0));
    }
}
