package com.stockdragon.modules.task.integration;

import com.jayway.jsonpath.JsonPath;
import com.stockdragon.libraries.instrumentsprovider.api.InstrumentsFetchingService;
import com.stockdragon.libraries.seaweed.api.FileStorage;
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

import java.time.Duration;
import java.time.Instant;

import static com.stockdragon.modules.task.integration.TaskTestApplication.BLOCKING_TASK;
import static com.stockdragon.modules.task.integration.TaskTestApplication.FAILURE_TASK;
import static com.stockdragon.modules.task.integration.TaskTestApplication.SUCCESS_TASK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@SpringBootTest(
        classes = TaskTestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.MOCK
)
@AutoConfigureMockMvc
class TaskIntegrationTest {

    private static final String MIGRATIONS = "../../database/migrations/ddl";
    private static final String INIT_SCRIPTS = "/docker-entrypoint-initdb.d/";
    private static final String EMAIL = "tasks@stockdragon.com";
    private static final Duration TIMEOUT = Duration.ofSeconds(15);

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
    private InstrumentsFetchingService instrumentsFetchingService;
    @MockitoBean
    private FileStorage fileStorage;
    @MockitoBean
    private FinancialInstrumentService financialInstrumentService;

    @Autowired
    private MockMvc mockMvc;

    private String authorization;

    @BeforeEach
    void authenticate() throws Exception {
        String body = """
                {"email":"%s","password":"password123"}
                """.formatted(EMAIL);
        var register = mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse();
        var response = register.getStatus() == 200
                ? register
                : mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                        .andExpect(status().isOk())
                        .andReturn().getResponse();
        authorization = "Bearer " + JsonPath.read(response.getContentAsString(), "$.token");
    }

    @Test
    void listsRegisteredTasks() throws Exception {
        mockMvc.perform(get("/api/v1/tasks").header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].key", hasItem(SUCCESS_TASK)))
                .andExpect(jsonPath("$[*].key", hasItem("xtb-instruments-sync")));
    }

    @Test
    void rejectsAnonymousRequests() throws Exception {
        mockMvc.perform(get("/api/v1/tasks")).andExpect(status().isUnauthorized());
    }

    @Test
    void runsTaskToSuccess() throws Exception {
        String executionId = start(SUCCESS_TASK);

        awaitStatus(executionId, "SUCCEEDED");

        mockMvc.perform(get("/api/v1/task-executions/{id}", executionId).header("Authorization", authorization))
                .andExpect(jsonPath("$.execution.taskKey").value(SUCCESS_TASK))
                .andExpect(jsonPath("$.execution.triggeredBy").value(EMAIL))
                .andExpect(jsonPath("$.execution.progressDone").value(1))
                .andExpect(jsonPath("$.execution.progressTotal").value(1))
                .andExpect(jsonPath("$.log", containsString("hello")));
        mockMvc.perform(get("/api/v1/tasks/{key}", SUCCESS_TASK).header("Authorization", authorization))
                .andExpect(jsonPath("$.lastExecution.executionId").value(executionId));
        mockMvc.perform(get("/api/v1/tasks/{key}/executions", SUCCESS_TASK).header("Authorization", authorization))
                .andExpect(jsonPath("$[0].executionId").value(executionId));
    }

    @Test
    void storesFailureOfTask() throws Exception {
        String executionId = start(FAILURE_TASK);

        awaitStatus(executionId, "FAILED");

        mockMvc.perform(get("/api/v1/task-executions/{id}", executionId).header("Authorization", authorization))
                .andExpect(jsonPath("$.execution.errorMessage").value("boom"));
    }

    @Test
    void rejectsSecondRunAndCancelsRunningTask() throws Exception {
        String executionId = start(BLOCKING_TASK);

        mockMvc.perform(post("/api/v1/tasks/{key}/executions", BLOCKING_TASK).header("Authorization", authorization))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/v1/task-executions/{id}/cancel", executionId).header("Authorization", authorization))
                .andExpect(status().isAccepted());

        awaitStatus(executionId, "CANCELLED");
        mockMvc.perform(post("/api/v1/task-executions/{id}/cancel", executionId).header("Authorization", authorization))
                .andExpect(status().isConflict());
    }

    @Test
    void returnsNotFoundForUnknownTask() throws Exception {
        mockMvc.perform(post("/api/v1/tasks/{key}/executions", "unknown").header("Authorization", authorization))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Task unknown not found"));
    }

    private String start(String taskKey) throws Exception {
        String response = mockMvc.perform(post("/api/v1/tasks/{key}/executions", taskKey).header("Authorization", authorization))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.execution.executionId");
    }

    private void awaitStatus(String executionId, String expected) throws Exception {
        Instant deadline = Instant.now().plus(TIMEOUT);
        String status;
        do {
            Thread.sleep(50);
            String response = mockMvc.perform(get("/api/v1/task-executions/{id}", executionId).header("Authorization", authorization))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            status = JsonPath.read(response, "$.execution.status");
        } while (!status.equals(expected) && Instant.now().isBefore(deadline));
        assertThat(status).isEqualTo(expected);
    }
}
