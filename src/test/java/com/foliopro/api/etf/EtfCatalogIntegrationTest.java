package com.foliopro.api.etf;

import com.foliopro.api.common.config.CacheConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EtfCatalogIntegrationTest {
    private static final String BASE = "/api/v1/etf-catalog/{market}";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired CacheManager caches;

    @BeforeEach
    void clean() {
        jdbc.update("DELETE FROM etf_category_favorites");
        jdbc.update("DELETE FROM etf_favorites");
        jdbc.update("DELETE FROM etf_category_members");
        jdbc.update("DELETE FROM etf_funds");
        jdbc.update("DELETE FROM etf_categories");
        // The tables were emptied behind the service's back, so nothing evicted the cached catalog.
        caches.getCache(CacheConfig.ETF_CATALOG).clear();
    }

    private long id(String json) {
        return ((Number) com.jayway.jsonpath.JsonPath.read(json, "$.id")).longValue();
    }

    private long category(String market, String kind, String name) throws Exception {
        return id(mvc.perform(post(BASE + "/categories", market).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"kind\":\"" + kind + "\",\"name\":\"" + name + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    private long etf(String market, String symbol, long... categoryIds) throws Exception {
        StringBuilder ids = new StringBuilder();
        for (long c : categoryIds) {
            ids.append(ids.length() == 0 ? "" : ",").append(c);
        }
        return id(mvc.perform(post(BASE + "/etfs", market).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"symbol\":\"" + symbol + "\",\"name\":\"" + symbol + " fund\",\"categoryIds\":[" + ids + "]}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    @Test
    void addsGroupsAndEtfsAndListsTypesBeforeSectorsInOrder() throws Exception {
        long large = category("india", "TYPE", "Large cap");
        long mid = category("India", "type", "Mid cap");
        long bank = category("India", "SECTOR", "Banking");
        long nifty = etf("India", "niftybees", large, bank);

        mvc.perform(get(BASE, "India")).andExpect(status().isOk())
                .andExpect(jsonPath("$.market").value("India"))
                .andExpect(jsonPath("$.categories[*].name", contains("Large cap", "Mid cap", "Banking")))
                .andExpect(jsonPath("$.categories[0].etfIds", contains((int) nifty)))
                .andExpect(jsonPath("$.categories[1].etfIds", empty()))
                .andExpect(jsonPath("$.etfs[0].symbol").value("NIFTYBEES"))
                .andExpect(jsonPath("$.etfs[0].favorite").value(false));

        mvc.perform(post(BASE + "/categories", "India").contentType(MediaType.APPLICATION_JSON)
                .content("{\"kind\":\"TYPE\",\"name\":\"large CAP\"}")).andExpect(status().isConflict());
        mvc.perform(get(BASE, "US")).andExpect(jsonPath("$.categories", empty()));
        org.junit.jupiter.api.Assertions.assertTrue(mid > 0);
    }

    @Test
    void keepsOneEtfPerSymbolAndReordersGroupsAndEtfs() throws Exception {
        long large = category("US", "TYPE", "Large cap");
        long growth = category("US", "TYPE", "Growth");
        long a = etf("US", "SPY", large);
        long b = etf("US", "QQQ", large);
        long again = etf("US", "spy", growth);
        org.junit.jupiter.api.Assertions.assertEquals(a, again);

        mvc.perform(put(BASE + "/category-order", "US").contentType(MediaType.APPLICATION_JSON)
                .content("{\"kind\":\"TYPE\",\"categoryIds\":[" + growth + "," + large + "]}")).andExpect(status().isNoContent());
        mvc.perform(put(BASE + "/categories/{c}/etf-order", "US", large).contentType(MediaType.APPLICATION_JSON)
                .content("{\"etfIds\":[" + b + "," + a + "]}")).andExpect(status().isNoContent());

        mvc.perform(get(BASE, "US"))
                .andExpect(jsonPath("$.categories[*].name", contains("Growth", "Large cap")))
                .andExpect(jsonPath("$.categories[1].etfIds", contains((int) b, (int) a)))
                .andExpect(jsonPath("$.categories[0].etfIds", contains((int) a)));

        mvc.perform(put(BASE + "/categories/{c}/etf-order", "US", large).contentType(MediaType.APPLICATION_JSON)
                .content("{\"etfIds\":[" + b + "]}")).andExpect(status().isBadRequest());
    }

    @Test
    void takesAnEtfOutOfAGroupWithoutDeletingItAndDeletesGroupsAndEtfs() throws Exception {
        long large = category("US", "TYPE", "Large cap");
        long a = etf("US", "SPY", large);
        long b = etf("US", "VOO", large);

        mvc.perform(delete(BASE + "/categories/{c}/etfs/{e}", "US", large, a)).andExpect(status().isNoContent());
        mvc.perform(get(BASE, "US")).andExpect(jsonPath("$.categories[0].etfIds", contains((int) b)))
                .andExpect(jsonPath("$.etfs", hasSize(2)));

        mvc.perform(post(BASE + "/categories/{c}/etfs", "US", large).contentType(MediaType.APPLICATION_JSON)
                .content("{\"etfId\":" + a + "}")).andExpect(status().isNoContent());
        mvc.perform(delete(BASE + "/etfs/{e}", "US", b)).andExpect(status().isNoContent());
        mvc.perform(get(BASE, "US")).andExpect(jsonPath("$.categories[0].etfIds", contains((int) a)));

        mvc.perform(delete(BASE + "/categories/{c}", "US", large)).andExpect(status().isNoContent());
        mvc.perform(get(BASE, "US")).andExpect(jsonPath("$.categories", empty()))
                .andExpect(jsonPath("$.etfs", hasSize(1)));
        mvc.perform(delete(BASE + "/categories/{c}", "US", large)).andExpect(status().isNotFound());
        mvc.perform(delete(BASE + "/etfs/{e}", "India", a)).andExpect(status().isNotFound());
    }

    private com.github.benmanes.caffeine.cache.stats.CacheStats cacheStats() {
        return ((CaffeineCache) caches.getCache(CacheConfig.ETF_CATALOG)).getNativeCache().stats();
    }

    @Test
    void readsTheSharedCatalogFromTheCacheAfterTheFirstOpening() throws Exception {
        long large = category("India", "TYPE", "Large cap");
        etf("India", "NIFTYBEES", large);

        mvc.perform(get(BASE, "India").param("userId", "7")).andExpect(status().isOk());
        long hits = cacheStats().hitCount();
        long misses = cacheStats().missCount();
        mvc.perform(get(BASE, "India").param("userId", "8"))
                .andExpect(jsonPath("$.categories[0].name").value("Large cap"))
                .andExpect(jsonPath("$.etfs[0].symbol").value("NIFTYBEES"));

        org.junit.jupiter.api.Assertions.assertEquals(hits + 1, cacheStats().hitCount());
        org.junit.jupiter.api.Assertions.assertEquals(misses, cacheStats().missCount());
    }

    @Test
    void everyCatalogEditIsVisibleOnTheNextOpeningAndFavoritesNeverWaitForTheCache() throws Exception {
        long large = category("India", "TYPE", "Large cap");
        mvc.perform(get(BASE, "India").param("userId", "7")).andExpect(jsonPath("$.etfs.length()").value(0));

        long a = etf("India", "NIFTYBEES", large);
        mvc.perform(get(BASE, "India").param("userId", "7"))
                .andExpect(jsonPath("$.etfs.length()").value(1))
                .andExpect(jsonPath("$.categories[0].etfIds[0]").value((int) a));

        // A favorite changes no cached table, yet the cached catalog already shows it, and only for this user.
        mvc.perform(put(BASE + "/favorites/{e}", "India", a).param("userId", "7").contentType(MediaType.APPLICATION_JSON)
                .content("{\"isFavorite\":true}")).andExpect(status().isNoContent());
        mvc.perform(get(BASE, "India").param("userId", "7")).andExpect(jsonPath("$.etfs[0].favorite").value(true));
        mvc.perform(get(BASE, "India").param("userId", "8")).andExpect(jsonPath("$.etfs[0].favorite").value(false));

        mvc.perform(delete(BASE + "/etfs/{e}", "India", a)).andExpect(status().isNoContent());
        mvc.perform(get(BASE, "India").param("userId", "7")).andExpect(jsonPath("$.etfs.length()").value(0));
        // The other market has its own entry and was not touched.
        mvc.perform(get(BASE, "US").param("userId", "7")).andExpect(jsonPath("$.etfs.length()").value(0));
    }

    @Test
    void keepsFavoritesPerUser() throws Exception {
        long large = category("India", "TYPE", "Large cap");
        long a = etf("India", "NIFTYBEES", large);

        mvc.perform(put(BASE + "/favorites/{e}", "India", a).param("userId", "7").contentType(MediaType.APPLICATION_JSON)
                .content("{\"isFavorite\":true}")).andExpect(status().isNoContent());
        mvc.perform(put(BASE + "/favorites/{e}", "India", a).param("userId", "7").contentType(MediaType.APPLICATION_JSON)
                .content("{\"isFavorite\":true}")).andExpect(status().isNoContent());

        mvc.perform(get(BASE, "India").param("userId", "7")).andExpect(jsonPath("$.etfs[0].favorite").value(true));
        mvc.perform(get(BASE, "India").param("userId", "8")).andExpect(jsonPath("$.etfs[0].favorite").value(false));

        mvc.perform(put(BASE + "/favorites/{e}", "India", a).param("userId", "7").contentType(MediaType.APPLICATION_JSON)
                .content("{\"isFavorite\":false}")).andExpect(status().isNoContent());
        mvc.perform(get(BASE, "India").param("userId", "7")).andExpect(jsonPath("$.etfs[0].favorite").value(false));
    }

    @Test
    void keepsFavoriteTypesPerUserAndForgetsThemWithTheType() throws Exception {
        long large = category("India", "TYPE", "Large cap");
        long other = category("India", "TYPE", "Gold");

        for (int i = 0; i < 2; i++) {
            mvc.perform(put(BASE + "/category-favorites/{c}", "India", large).param("userId", "7")
                    .contentType(MediaType.APPLICATION_JSON).content("{\"isFavorite\":true}"))
                    .andExpect(status().isNoContent());
        }

        mvc.perform(get(BASE, "India").param("userId", "7"))
                .andExpect(jsonPath("$.categories[?(@.name=='Large cap')].favorite").value(true))
                .andExpect(jsonPath("$.categories[?(@.name=='Gold')].favorite").value(false));
        mvc.perform(get(BASE, "India").param("userId", "8"))
                .andExpect(jsonPath("$.categories[?(@.name=='Large cap')].favorite").value(false));
        mvc.perform(put(BASE + "/category-favorites/{c}", "US", large).param("userId", "7")
                .contentType(MediaType.APPLICATION_JSON).content("{\"isFavorite\":true}"))
                .andExpect(status().isNotFound());

        mvc.perform(put(BASE + "/category-favorites/{c}", "India", large).param("userId", "7")
                .contentType(MediaType.APPLICATION_JSON).content("{\"isFavorite\":false}"))
                .andExpect(status().isNoContent());
        mvc.perform(get(BASE, "India").param("userId", "7"))
                .andExpect(jsonPath("$.categories[?(@.name=='Large cap')].favorite").value(false));

        mvc.perform(put(BASE + "/category-favorites/{c}", "India", other).param("userId", "7")
                .contentType(MediaType.APPLICATION_JSON).content("{\"isFavorite\":true}"));
        mvc.perform(delete(BASE + "/categories/{c}", "India", other)).andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertEquals(0,
                jdbc.queryForObject("SELECT COUNT(*) FROM etf_category_favorites", Integer.class));
    }

    private String upload(String market, String csv) throws Exception {
        return mvc.perform(multipart(BASE + "/import", market)
                        .file(new MockMultipartFile("file", "etfs.csv", "text/csv", csv.getBytes())))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    @Test
    void importsTheColumnLayoutTypeNamesAcrossAndSymbolsBelowAndExportsTheSame() throws Exception {
        String file = "Nifty 50,Banking (Nifty Bank / Top 10 Banks),Gold,Empty type\r\n"
                + "NIFTYBEES,BANKBEES,GOLDBEES,\r\n"
                + "junior bees,NIFTYBEES,,\r\n"
                + "ABC,,SBIGOLD,\r\n";
        mvc.perform(multipart(BASE + "/import", "India")
                        .file(new MockMultipartFile("file", "India ETFs by Type.csv", "text/csv", file.getBytes())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoriesAdded").value(4))
                .andExpect(jsonPath("$.etfsAdded").value(5))
                .andExpect(jsonPath("$.membershipsAdded").value(6))
                .andExpect(jsonPath("$.rowsSkipped").value(1));

        mvc.perform(get(BASE, "India"))
                .andExpect(jsonPath("$.categories[*].kind", everyItem(is("TYPE"))))
                .andExpect(jsonPath("$.categories[*].name",
                        contains("Nifty 50", "Banking (Nifty Bank / Top 10 Banks)", "Gold", "Empty type")))
                .andExpect(jsonPath("$.categories[0].etfIds", hasSize(2)))
                .andExpect(jsonPath("$.categories[1].etfIds", hasSize(2)))
                .andExpect(jsonPath("$.etfs[*].symbol", containsInAnyOrder("NIFTYBEES", "BANKBEES", "GOLDBEES", "ABC", "SBIGOLD")));

        String csv = mvc.perform(get(BASE + "/export", "India")).andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("india-etfs.csv")))
                .andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertEquals("Nifty 50,Banking (Nifty Bank / Top 10 Banks),Gold,Empty type\r\n"
                + "NIFTYBEES,BANKBEES,GOLDBEES,\r\nABC,NIFTYBEES,SBIGOLD,\r\n", csv);

        // Again: nothing new. The one symbol with a space in it was skipped both times.
        mvc.perform(multipart(BASE + "/import", "India")
                        .file(new MockMultipartFile("file", "etfs.csv", "text/csv", csv.getBytes())))
                .andExpect(jsonPath("$.categoriesAdded").value(0))
                .andExpect(jsonPath("$.etfsAdded").value(0))
                .andExpect(jsonPath("$.membershipsAdded").value(0))
                .andExpect(jsonPath("$.rowsSkipped").value(0));
    }

    @Test
    void addsNewSymbolsToATypeThatExistsAndKeepsTheOrderOfWhatWasThere() throws Exception {
        upload("US", "S&P 500,Gold\r\nSPY,GLD\r\nIVV,\r\n");
        String again = upload("US", "gold,S&P 500\r\nIAU,VOO\r\n");

        org.junit.jupiter.api.Assertions.assertTrue(again.contains("\"categoriesAdded\":0"));
        mvc.perform(get(BASE, "US"))
                .andExpect(jsonPath("$.categories[*].name", contains("S&P 500", "Gold")))
                .andExpect(jsonPath("$.categories[0].etfIds", hasSize(3)))
                .andExpect(jsonPath("$.categories[1].etfIds", hasSize(2)));
        String csv = mvc.perform(get(BASE + "/export", "US")).andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertEquals("S&P 500,Gold\r\nSPY,GLD\r\nIVV,IAU\r\nVOO,\r\n", csv);
    }

    @Test
    void stillImportsRowsWithKindGroupAndSymbolColumns() throws Exception {
        String file = "kind,group,symbol,name\r\nTYPE,Large cap,NIFTYBEES,Nifty\r\nTYPE,Large cap,JUNIORBEES,\"Junior, Nifty\"\r\n"
                + "SECTOR,Banking,BANKBEES,Bank\r\nTYPE,Hybrid,,\r\nOTHER,x,AAA,\r\nTYPE,Large cap,bad symbol,\r\n";
        String result = upload("India", file);
        org.junit.jupiter.api.Assertions.assertTrue(result.contains("\"categoriesAdded\":3"));
        org.junit.jupiter.api.Assertions.assertTrue(result.contains("\"rowsSkipped\":2"));

        mvc.perform(get(BASE, "India"))
                .andExpect(jsonPath("$.categories[*].name", contains("Large cap", "Hybrid", "Banking")))
                .andExpect(jsonPath("$.etfs[?(@.symbol=='JUNIORBEES')].name", contains("Junior, Nifty")));
    }

    @Test
    void rejectsAnEmptyFileAndAFirstRowWithNoTypeNames() throws Exception {
        mvc.perform(multipart(BASE + "/import", "India")
                        .file(new MockMultipartFile("file", "etfs.csv", "text/csv", ",,\r\nSPY,,\r\n".getBytes())))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart(BASE + "/import", "India")
                        .file(new MockMultipartFile("file", "etfs.csv", "text/csv", new byte[0])))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsAnUnknownMarketAndABadSymbol() throws Exception {
        mvc.perform(get(BASE, "mars")).andExpect(status().isBadRequest());
        long large = category("US", "TYPE", "Large cap");
        mvc.perform(post(BASE + "/etfs", "US").contentType(MediaType.APPLICATION_JSON)
                .content("{\"symbol\":\"a b\",\"categoryIds\":[" + large + "]}")).andExpect(status().isBadRequest());
    }
}
