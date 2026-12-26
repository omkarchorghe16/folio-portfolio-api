package com.foliopro.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import tools.jackson.databind.ObjectMapper;
import java.sql.Connection;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Runs the application the way production does (Flyway migrates, Hibernate only validates) on a throwaway PostgreSQL 16 in
 * Docker, so a migration or an entity that H2 accepts but PostgreSQL does not fails here. Skipped when Docker is not running.
 * Tagged `postgres`: `mvn verify -DexcludedGroups=postgres` leaves it out (see the excludedGroups property in pom.xml).
 */
@Tag("postgres")
@Testcontainers(disabledWithoutDocker = true)
// The calls here carry no token.
@SpringBootTest(properties = "app.auth.allow-anonymous=true")
@AutoConfigureMockMvc
class PostgresMigrationIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void everyMigrationFileIsAppliedAndHibernateValidatesTheEntitiesAgainstIt() throws Exception {
        int migrationFiles = new PathMatchingResourcePatternResolver().getResources("classpath:db/migration/V*.sql").length;
        Integer appliedMigrations = jdbc.queryForObject("SELECT COUNT(*) FROM flyway_schema_history WHERE success", Integer.class);
        assertEquals(migrationFiles, appliedMigrations);
    }

    @Test
    void theH2TestSchemaHasTheSameTablesAndColumnsAsTheMigrations() throws Exception {
        Set<String> migrated = new TreeSet<>(jdbc.queryForList(
                "SELECT table_name || '.' || column_name FROM information_schema.columns "
                        + "WHERE table_schema = 'public' AND table_name <> 'flyway_schema_history'",
                String.class));
        Set<String> mirrored = listTestSchemaColumns();

        Set<String> missingFromTestSchema = new TreeSet<>(migrated);
        missingFromTestSchema.removeAll(mirrored);
        Set<String> notInMigrations = new TreeSet<>(mirrored);
        notInMigrations.removeAll(migrated);

        assertTrue(missingFromTestSchema.isEmpty() && notInMigrations.isEmpty(),
                "src/test/resources/test-schema.sql must mirror the Flyway migrations. Missing from test-schema.sql: "
                        + missingFromTestSchema + "; only in test-schema.sql: " + notInMigrations);
    }

    @Test
    void aWatchlistWithAnItemIsSavedAndReadBackFromPostgres() throws Exception {
        String created = mvc.perform(post("/api/v1/watchlists").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Postgres list\",\"market\":\"US\",\"userId\":1}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long watchlistId = mapper.readTree(created).get("id").asLong(0);

        mvc.perform(post("/api/v1/watchlists/" + watchlistId + "/items").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"symbol\":\"AAPL\",\"name\":\"Apple Inc.\",\"isFavorite\":true}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].isFavorite").value(true));

        mvc.perform(get("/api/v1/watchlists?market=US"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name=='Postgres list')].items[0].symbol").value("AAPL"));
    }

    @Test
    void twoPortfolioEntriesWithNoSubTypeForTheSameMonthAndAssetTypeAreRefused() {
        String insertEntry = "INSERT INTO portfolio_entries_usa (user_id, entry_month, asset_type, sub_asset_type_id, "
                + "invested_amount, current_value) VALUES (1, DATE '2026-01-01', 'EQUITY', NULL, 10, 10)";
        jdbc.update(insertEntry);
        assertThrows(DuplicateKeyException.class, () -> jdbc.update(insertEntry));
    }

    /** The tables and columns of src/test/resources/test-schema.sql, as table.column in lower case. */
    private Set<String> listTestSchemaColumns() throws Exception {
        DriverManagerDataSource h2 = new DriverManagerDataSource("jdbc:h2:mem:schemaparity;MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        try (Connection connection = h2.getConnection()) {
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("test-schema.sql"));
        }
        return new TreeSet<>(new JdbcTemplate(h2).queryForList(
                "SELECT LOWER(table_name) || '.' || LOWER(column_name) FROM information_schema.columns WHERE table_schema = 'PUBLIC'",
                String.class));
    }
}
