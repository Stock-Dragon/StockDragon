package com.stockdragon.modules.wallet.integration;

import com.jayway.jsonpath.JsonPath;
import com.stockdragon.libraries.seaweed.api.FileStorage;
import com.stockdragon.libraries.seaweed.model.dto.StoredFile;
import com.stockdragon.modules.wallet.model.dto.FinancialInstrumentData;
import com.stockdragon.modules.wallet.repository.FinancialInstrumentRepository;
import com.stockdragon.modules.wallet.service.api.FinancialInstrumentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@SpringBootTest(
        classes = WalletTestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.MOCK
)
@AutoConfigureMockMvc
class WalletIntegrationTest {

    private static final String MIGRATIONS = "../../database/migrations/ddl";
    private static final String INIT_SCRIPTS = "/docker-entrypoint-initdb.d/";
    private static final byte[] PNG = {7, 8, 9};

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16")
            .withCopyFileToContainer(MountableFile.forHostPath(MIGRATIONS), INIT_SCRIPTS);

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("stockdragon.security.jwt.secret", () -> "test-secret-key-min-32-characters-long-for-hs256");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
    }

    @MockitoBean
    private FileStorage fileStorage;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FinancialInstrumentService financialInstrumentService;

    @Autowired
    private FinancialInstrumentRepository financialInstrumentRepository;

    @BeforeEach
    void seedInstruments() {
        financialInstrumentService.upsertAll(List.of(
                instrument("AAPL.US", "Apple Inc", "AAPL.US"),
                instrument("MSFT.US", "Microsoft Corp", null),
                instrument("NVDA.US", "NVIDIA Corp", null)));
        when(fileStorage.getFiles(anyList())).thenReturn(List.of(StoredFile.png("AAPL.US.png", PNG)));
    }

    @Test
    void listsInstrumentsPageSortedBySymbol() throws Exception {
        mockMvc.perform(get("/api/v1/instruments").param("page", "0").param("size", "2")
                        .header("Authorization", login("instruments@stockdragon.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].symbol").value("AAPL.US"))
                .andExpect(jsonPath("$.content[0].logoPng").value(Base64.getEncoder().encodeToString(PNG)))
                .andExpect(jsonPath("$.content[1].symbol").value("MSFT.US"))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void searchesInstrumentsBySymbolAndNameIgnoringCase() throws Exception {
        String auth = login("search@stockdragon.com");

        mockMvc.perform(get("/api/v1/instruments").param("query", "apple").header("Authorization", auth))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].symbol").value("AAPL.US"));
        mockMvc.perform(get("/api/v1/instruments").param("query", "corp").header("Authorization", auth))
                .andExpect(jsonPath("$.totalElements").value(2));
        mockMvc.perform(get("/api/v1/instruments").param("query", "_").header("Authorization", auth))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void returnsNotFoundForUnknownInstrument() throws Exception {
        mockMvc.perform(get("/api/v1/instruments/{id}", UUID.randomUUID())
                        .header("Authorization", login("unknown@stockdragon.com")))
                .andExpect(status().isNotFound());
    }

    @Test
    void managesPositionsInWallet() throws Exception {
        String auth = login("wallet@stockdragon.com");
        String instrumentId = instrumentId("AAPL.US");

        mockMvc.perform(get("/api/v1/wallet").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.positions.length()").value(0));

        String created = mockMvc.perform(post("/api/v1/wallet/positions").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"financialInstrumentId":"%s","quantity":2.5}
                                """.formatted(instrumentId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.financialInstrument.symbol").value("AAPL.US"))
                .andReturn().getResponse().getContentAsString();
        String positionId = JsonPath.read(created, "$.positionId");

        mockMvc.perform(post("/api/v1/wallet/positions").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"financialInstrumentId":"%s","quantity":1}
                                """.formatted(instrumentId)))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/v1/wallet/positions/{id}", positionId).header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"quantity":10.123456}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(10.123456));

        mockMvc.perform(get("/api/v1/wallet").header("Authorization", auth))
                .andExpect(jsonPath("$.positions.length()").value(1))
                .andExpect(jsonPath("$.positions[0].positionId").value(positionId))
                .andExpect(jsonPath("$.positions[0].quantity").value(10.123456))
                .andExpect(jsonPath("$.positions[0].financialInstrument.logoPng")
                        .value(Base64.getEncoder().encodeToString(PNG)));

        mockMvc.perform(delete("/api/v1/wallet/positions/{id}", positionId).header("Authorization", auth))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/wallet").header("Authorization", auth))
                .andExpect(jsonPath("$.positions.length()").value(0));
    }

    @Test
    void hidesPositionsOfOtherUsers() throws Exception {
        String owner = login("owner@stockdragon.com");
        String other = login("other@stockdragon.com");
        String created = mockMvc.perform(post("/api/v1/wallet/positions").header("Authorization", owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"financialInstrumentId":"%s","quantity":1}
                                """.formatted(instrumentId("MSFT.US"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String positionId = JsonPath.read(created, "$.positionId");

        mockMvc.perform(delete("/api/v1/wallet/positions/{id}", positionId).header("Authorization", other))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch("/api/v1/wallet/positions/{id}", positionId).header("Authorization", other)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"quantity":5}
                                """))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/wallet").header("Authorization", owner))
                .andExpect(jsonPath("$.positions.length()").value(1));
    }

    @Test
    void rejectsInvalidQuantityAndUnknownInstrument() throws Exception {
        String auth = login("invalid@stockdragon.com");

        mockMvc.perform(post("/api/v1/wallet/positions").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"financialInstrumentId":"%s","quantity":0}
                                """.formatted(instrumentId("NVDA.US"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("quantity")));
        mockMvc.perform(post("/api/v1/wallet/positions").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"financialInstrumentId":"%s","quantity":1}
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isNotFound());
    }

    @Test
    void createsSingleWalletForConcurrentFirstRequests() throws Exception {
        String auth = login("concurrent@stockdragon.com");

        List<CompletableFuture<String>> requests = List.of(walletIdAsync(auth), walletIdAsync(auth), walletIdAsync(auth));

        List<String> walletIds = requests.stream().map(CompletableFuture::join).toList();
        assertThat(walletIds).doesNotContainNull().containsOnly(walletIds.getFirst());
    }

    @Test
    void rejectsAnonymousRequests() throws Exception {
        mockMvc.perform(get("/api/v1/wallet")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/instruments")).andExpect(status().isUnauthorized());
    }

    private CompletableFuture<String> walletIdAsync(String auth) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String response = mockMvc.perform(get("/api/v1/wallet").header("Authorization", auth))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString();
                return JsonPath.read(response, "$.walletId");
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }

    private String instrumentId(String symbol) {
        return financialInstrumentRepository.findAllBySymbolIn(List.of(symbol)).getFirst().getId().toString();
    }

    private String login(String email) throws Exception {
        String body = """
                {"email":"%s","password":"password123"}
                """.formatted(email);
        var register = mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse();
        var response = register.getStatus() == 200
                ? register
                : mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                        .andExpect(status().isOk())
                        .andReturn().getResponse();
        return "Bearer " + JsonPath.read(response.getContentAsString(), "$.token");
    }

    private FinancialInstrumentData instrument(String symbol, String name, String logoFileId) {
        return new FinancialInstrumentData(symbol, name, null, "cashstocks", "US", "NASDAQ", "USD", logoFileId);
    }
}
