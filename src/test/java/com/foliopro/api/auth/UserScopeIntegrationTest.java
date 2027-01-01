package com.foliopro.api.auth;

import tools.jackson.databind.ObjectMapper;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.net.URI;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Every data call answers only for the person in the token; the admin may name others. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
// Its own in-memory database: this class has its own application context, which runs the schema script again.
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:userscope;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
class UserScopeIntegrationTest {
    private static final RSAKey SIGNER = signer("test-key");
    private static final RSAKey OTHER_SIGNER = signer("test-key");

    @TestConfiguration
    static class Keys {
        @Bean
        @Primary
        JwksSource testKeys() {
            return () -> new JWKSet(SIGNER.toPublicJWK());
        }
    }

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper mapper;

    private static RSAKey signer(String id) {
        try {
            return new RSAKeyGenerator(2048).keyID(id).generate();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    /** Signed by the right key, right issuer, not expired, but without the sub claim that names the account. */
    private static String tokenWithoutSubject() {
        try {
            JWTClaimsSet claims = new JWTClaimsSet.Builder().issuer("folio-accounts-api").claim("role", "USER")
                    .expirationTime(Date.from(Instant.now().plusSeconds(600))).build();
            SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(SIGNER.getKeyID()).build(), claims);
            jwt.sign(new RSASSASigner(SIGNER));
            return "Bearer " + jwt.serialize();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static String token(long accountId, String role, RSAKey key, Instant expires, String issuer) {
        try {
            JWTClaimsSet claims = new JWTClaimsSet.Builder().issuer(issuer).subject(Long.toString(accountId))
                    .claim("role", role).claim("sid", "s").jwtID(UUID.randomUUID().toString())
                    .expirationTime(Date.from(expires)).build();
            SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(), claims);
            jwt.sign(new RSASSASigner(key));
            return "Bearer " + jwt.serialize();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static String user(long accountId) {
        return token(accountId, "USER", SIGNER, Instant.now().plusSeconds(600), "folio-accounts-api");
    }

    private static String admin() {
        return token(1, "ADMIN", SIGNER, Instant.now().plusSeconds(600), "folio-accounts-api");
    }

    @Test
    void notesBelongToTheTokensAccountEvenForTheAdmin() throws Exception {
        String note = "{\"title\":\"\",\"body\":\"private\",\"done\":false}";
        String created = mvc.perform(post("/api/v1/notes").header("Authorization", user(5101))
                        .contentType(MediaType.APPLICATION_JSON).content(note))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(created).get("id").asLong(0);

        for (String other : new String[] {user(5102), admin()}) {
            mvc.perform(get("/api/v1/notes").header("Authorization", other))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
            mvc.perform(put("/api/v1/notes/{id}", id).header("Authorization", other)
                    .contentType(MediaType.APPLICATION_JSON).content(note)).andExpect(status().isNotFound());
            mvc.perform(delete("/api/v1/notes/{id}", id).header("Authorization", other))
                    .andExpect(status().isNotFound());
        }
        mvc.perform(get("/api/v1/notes").header("Authorization", user(5101)))
                .andExpect(jsonPath("$.length()").value(1));
    }

    private ResultActions createList(String bearer, String name, String body) throws Exception {
        return mvc.perform(post("/api/v1/watchlists").header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body.formatted(name)));
    }

    private long createdBy(String bearer, String name) throws Exception {
        String response = createList(bearer, name, "{\"name\":\"%s\",\"market\":\"US\"}").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(response).get("id").asLong(0);
    }

    @Test
    void aNewUserStartsWithNothingAndSeesNoneOfTheAdminsData() throws Exception {
        String adminToken = admin();
        long adminList = createdBy(adminToken, "Admin only list");
        mvc.perform(post("/api/v1/watchlists/us/" + adminList + "/items").header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"items\":[{\"symbol\":\"AAPL\",\"name\":\"Apple\"}]}"))
                .andExpect(status().isCreated());

        String newUser = user(5001);
        mvc.perform(get("/api/v1/watchlists").header("Authorization", newUser)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/v1/users/5001/stock-holdings/us").header("Authorization", newUser))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/v1/users/5001/portfolio-entries/us/summary").header("Authorization", newUser))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/watchlists").header("Authorization", adminToken)).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name=='Admin only list')]").exists());
    }

    @Test
    void aUserCannotNameAnotherUserInThePathOrTheQuery() throws Exception {
        String ana = user(5002);
        // The filter refuses with the same RFC 9457 problem as the controllers: standard members plus message and details.
        mvc.perform(get("/api/v1/users/1/stock-holdings/us").header("Authorization", ana)).andExpect(status().isForbidden())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.title").value("Forbidden"))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.detail").value("This belongs to another user"))
                .andExpect(jsonPath("$.instance").value("/api/v1/users/1/stock-holdings/us"))
                .andExpect(jsonPath("$.message").value("This belongs to another user"))
                .andExpect(jsonPath("$.details").isMap());
        mvc.perform(get("/api/v1/watchlists?userId=1").header("Authorization", ana)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/users/5002/stock-holdings/us").header("Authorization", ana)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/watchlists?userId=5002").header("Authorization", ana)).andExpect(status().isOk());
    }

    /** Spring decodes the path before it finds the controller, so the filter must compare the decoded path. */
    @Test
    void anotherSpellingOfThePathDoesNotGetPastTheCheck() throws Exception {
        for (String path : new String[] {"/api/v1/%75sers/1/stock-holdings/us", "/%61pi/v1/users/1/stock-holdings/us",
                "/api/v1/users;x=1/1/stock-holdings/us", "/api/v1/users/%31/stock-holdings/us"}) {
            mvc.perform(get(URI.create(path)).header("Authorization", user(5002))).andExpect(status().isForbidden());
        }
        mvc.perform(get(URI.create("/api/v1/%75sers/5002/stock-holdings/us")).header("Authorization", user(5002)))
                .andExpect(status().isOk());
    }

    @Test
    void aCallThatNamesNoUserActsAsThePersonInTheToken() throws Exception {
        String ana = user(5003);
        long created = createdBy(ana, "Ana list");
        mvc.perform(get("/api/v1/watchlists").header("Authorization", ana)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].userId").value(5003));
        // The same call by another person does not find it.
        mvc.perform(get("/api/v1/watchlists/" + created).header("Authorization", user(5004)))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/watchlists/" + created).header("Authorization", user(5004)))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/v1/watchlists/" + created + "/items/AAPL").header("Authorization", user(5004))
                .contentType(MediaType.APPLICATION_JSON).content("{\"symbol\":\"AAPL\"}")).andExpect(status().isNotFound());
        // The owner and an admin can.
        mvc.perform(get("/api/v1/watchlists/" + created).header("Authorization", ana)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/watchlists/" + created).header("Authorization", admin())).andExpect(status().isOk());
    }

    @Test
    void aUserCannotCreateForSomeoneElseButTheAdminMay() throws Exception {
        createList(user(5005), "Sneaky", "{\"name\":\"%s\",\"market\":\"US\",\"userId\":1}")
                .andExpect(status().isForbidden());
        createList(user(5005), "Mine", "{\"name\":\"%s\",\"market\":\"US\",\"userId\":5005}").andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(5005));
        createList(admin(), "Made by admin", "{\"name\":\"%s\",\"market\":\"US\",\"userId\":5006}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.userId").value(5006));
    }

    @Test
    void theAdminMayReadAnotherUsersData() throws Exception {
        mvc.perform(get("/api/v1/users/5002/stock-holdings/us").header("Authorization", admin()))
                .andExpect(status().isOk());
        createList(user(5008), "Someone's list", "{\"name\":\"%s\",\"market\":\"US\"}").andExpect(status().isOk());
        mvc.perform(get("/api/v1/watchlists?userId=5008").header("Authorization", admin())).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(5008));
    }

    @Test
    void badTokensAreRefusedWith401() throws Exception {
        String expired = token(5007, "USER", SIGNER, Instant.now().minusSeconds(60), "folio-accounts-api");
        String wrongIssuer = token(5007, "USER", SIGNER, Instant.now().plusSeconds(600), "someone-else");
        String wrongKey = token(5007, "USER", OTHER_SIGNER, Instant.now().plusSeconds(600), "folio-accounts-api");
        String noSubject = tokenWithoutSubject();
        for (String bad : new String[] {expired, wrongIssuer, wrongKey, noSubject, "Bearer not-a-token"}) {
            mvc.perform(get("/api/v1/watchlists").header("Authorization", bad)).andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401));
        }
    }

    @Test
    void callsWithoutATokenStillWorkDuringTheMoveAndDocsAndProbesAreOpen() throws Exception {
        mvc.perform(get("/api/v1/users/1/stock-holdings/us")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        assertThat(mvc.perform(get("/v3/api-docs")).andReturn().getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void onlyAnAdminChangesTheEtfCatalogButEveryoneReadsExportsAndKeepsFavorites() throws Exception {
        String base = "/api/v1/etf-catalog/US";
        String type = "{\"kind\":\"TYPE\",\"name\":\"Large cap\"}";
        String etf = "{\"symbol\":\"SPY\",\"name\":\"SPDR\",\"categoryIds\":[]}";
        String csv = "kind,group,description,symbol,name,notes\nTYPE,Index,,SPY,SPDR,\n";
        org.springframework.mock.web.MockMultipartFile file =
                new org.springframework.mock.web.MockMultipartFile("file", "etfs.csv", "text/csv", csv.getBytes());

        // A normal user is refused every change to the shared catalog.
        mvc.perform(post(base + "/categories").header("Authorization", user(5011)).contentType(MediaType.APPLICATION_JSON)
                .content(type)).andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
        mvc.perform(post(base + "/etfs?userId=5011").header("Authorization", user(5011)).contentType(MediaType.APPLICATION_JSON)
                .content(etf)).andExpect(status().isForbidden());
        mvc.perform(multipart(base + "/import").file(file).header("Authorization", user(5011))).andExpect(status().isForbidden());
        mvc.perform(delete(base + "/categories/1").header("Authorization", user(5011))).andExpect(status().isForbidden());
        mvc.perform(delete(base + "/etfs/1").header("Authorization", user(5011))).andExpect(status().isForbidden());
        mvc.perform(post(base + "/categories/1/etfs").header("Authorization", user(5011)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"etfId\":1}")).andExpect(status().isForbidden());
        mvc.perform(delete(base + "/categories/1/etfs/1").header("Authorization", user(5011))).andExpect(status().isForbidden());

        // The admin may, and the user still reads, exports and sets favorites.
        mvc.perform(multipart(base + "/import").file(file).header("Authorization", admin())).andExpect(status().isOk());
        mvc.perform(get(base + "?userId=5011").header("Authorization", user(5011))).andExpect(status().isOk());
        mvc.perform(get(base + "/export").header("Authorization", user(5011))).andExpect(status().isOk());
        mvc.perform(put(base + "/favorites/999999?userId=5011").header("Authorization", user(5011))
                .contentType(MediaType.APPLICATION_JSON).content("{\"favorite\":true}"))
                .andExpect(result -> assertThat(result.getResponse().getStatus()).isNotEqualTo(403));
    }
}
