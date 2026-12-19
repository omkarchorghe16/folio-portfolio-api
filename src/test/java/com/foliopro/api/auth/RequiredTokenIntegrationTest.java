package com.foliopro.api.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** With allow-anonymous off, every /api call needs a token. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {"app.auth.allow-anonymous=false",
        "spring.datasource.url=jdbc:h2:mem:requiredtoken;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"})
class RequiredTokenIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void aCallWithoutATokenIsRefusedButProbesAndPreflightAreNot() throws Exception {
        mvc.perform(get("/api/v1/watchlists")).andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"));
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(options("/api/v1/watchlists").header("Origin", "http://localhost:4200")
                .header("Access-Control-Request-Method", "GET")).andExpect(status().isOk());
    }
}
