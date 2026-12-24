package com.foliopro.api.common.ratelimit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The real application refuses the third import of an address in a minute. The files are empty, so nothing is imported:
 * the limit is counted before the controller reads the file.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {"ratelimit.enabled=true", "ratelimit.import-per-address-per-minute=2",
        // Its own database: this context is built beside the others, and the schema script runs once per database.
        "spring.datasource.url=jdbc:h2:mem:folio-rate-limit;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"})
class ImportRateLimitWiringTest {

    @Autowired
    private MockMvc mvc;

    private org.springframework.test.web.servlet.ResultActions importEmpty() throws Exception {
        return mvc.perform(multipart("/api/v1/watchlists/import")
                .file(new MockMultipartFile("file", "w.csv", "text/csv", new byte[0])));
    }

    @Test
    void theApplicationAnswers429WithRetryAfterPastTheConfiguredLimit() throws Exception {
        for (int i = 0; i < 2; i++) {
            importEmpty().andExpect(status().is(org.hamcrest.Matchers.not(429)));
        }

        importEmpty().andExpect(status().isTooManyRequests()).andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.startsWith("Too many imports.")));
    }
}
