package com.stockdragon.libraries.stockquotes.client.alpaca;

import com.stockdragon.libraries.stockquotes.config.AlpacaProperties;
import com.stockdragon.libraries.stockquotes.config.AlpacaRestClientConfig;
import com.stockdragon.libraries.stockquotes.exception.InvalidSymbolsBatchException;
import com.stockdragon.libraries.stockquotes.exception.ProviderAuthenticationException;
import com.stockdragon.libraries.stockquotes.exception.ProviderUnavailableException;
import com.stockdragon.libraries.stockquotes.exception.RateLimitExceededException;
import com.stockdragon.libraries.stockquotes.model.type.AlpacaFeed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AlpacaSnapshotsClientTest {

    private static final String BASE_URL = "http://alpaca.test";
    private static final Instant NOW = Instant.parse("2026-12-08T15:00:00Z");

    private MockRestServiceServer server;
    private AlpacaSnapshotsClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(BASE_URL)
                .defaultHeader(AlpacaRestClientConfig.HEADER_API_KEY_ID, "key-123")
                .defaultHeader(AlpacaRestClientConfig.HEADER_API_SECRET_KEY, "secret-456");
        server = MockRestServiceServer.bindTo(builder).build();

        AlpacaProperties properties = new AlpacaProperties(
                BASE_URL,
                "key-123",
                "secret-456",
                AlpacaFeed.IEX,
                100,
                Duration.ofSeconds(5),
                Duration.ofSeconds(10)
        );
        client = new AlpacaSnapshotsClient(builder.build(), properties, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void fetchesSnapshotsAndFiltersNullEntries() {
        server.expect(requestTo(startsWith(BASE_URL + "/v2/stocks/snapshots")))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(AlpacaRestClientConfig.HEADER_API_KEY_ID, "key-123"))
                .andExpect(header(AlpacaRestClientConfig.HEADER_API_SECRET_KEY, "secret-456"))
                .andExpect(queryParam("symbols", "AAPL,UNKNOWN"))
                .andExpect(queryParam("feed", "iex"))
                .andRespond(withSuccess("""
                        {
                          "AAPL": {
                            "latestTrade": {
                              "t": "2026-12-08T14:59:55Z",
                              "x": "V",
                              "p": 242.50,
                              "s": 100,
                              "c": ["@"],
                              "i": 42,
                              "z": "C"
                            },
                            "latestQuote": {
                              "t": "2026-12-08T14:59:56Z",
                              "ax": "V",
                              "ap": 242.55,
                              "as": 200,
                              "bx": "V",
                              "bp": 242.48,
                              "bs": 150,
                              "c": ["R"],
                              "z": "C"
                            },
                            "minuteBar": {
                              "t": "2026-12-08T14:59:00Z",
                              "o": 242.10,
                              "h": 242.60,
                              "l": 242.05,
                              "c": 242.50,
                              "v": 1200,
                              "n": 15,
                              "vw": 242.33
                            },
                            "dailyBar": {
                              "t": "2026-12-08T05:00:00Z",
                              "o": 240.00,
                              "h": 243.00,
                              "l": 239.50,
                              "c": 242.50,
                              "v": 150000,
                              "n": 2400,
                              "vw": 241.80
                            },
                            "prevDailyBar": {
                              "t": "2026-12-07T05:00:00Z",
                              "o": 238.00,
                              "h": 240.50,
                              "l": 237.80,
                              "c": 240.00,
                              "v": 140000,
                              "n": 2100,
                              "vw": 239.40
                            }
                          },
                          "UNKNOWN": null
                        }
                        """, MediaType.APPLICATION_JSON));

        var result = client.fetchSnapshots(List.of("AAPL", "UNKNOWN"));

        assertThat(result).containsOnlyKeys("AAPL");
        var snapshot = result.get("AAPL");
        assertThat(snapshot.latestTrade().p()).isEqualByComparingTo(new BigDecimal("242.50"));
        assertThat(snapshot.latestQuote().bp()).isEqualByComparingTo(new BigDecimal("242.48"));
        assertThat(snapshot.dailyBar().v()).isEqualTo(150000L);
        assertThat(snapshot.prevDailyBar().c()).isEqualByComparingTo(new BigDecimal("240.00"));
        server.verify();
    }

    @Test
    void throwsAuthenticationExceptionOn401Or403() {
        server.expect(requestTo(startsWith(BASE_URL + "/v2/stocks/snapshots")))
                .andRespond(withStatus(HttpStatus.FORBIDDEN));

        assertThatThrownBy(() -> client.fetchSnapshots(List.of("AAPL")))
                .isInstanceOf(ProviderAuthenticationException.class);
    }

    @Test
    void throwsRateLimitExceptionWithResetHeaderOn429() {
        Instant resetAt = NOW.plusSeconds(45);
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-RateLimit-Reset", String.valueOf(resetAt.getEpochSecond()));

        server.expect(requestTo(startsWith(BASE_URL + "/v2/stocks/snapshots")))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).headers(headers));

        assertThatThrownBy(() -> client.fetchSnapshots(List.of("AAPL")))
                .isInstanceOf(RateLimitExceededException.class)
                .satisfies(ex -> assertThat(((RateLimitExceededException) ex).getRetryAt()).isEqualTo(resetAt));
    }

    @Test
    void throwsInvalidSymbolsBatchExceptionOn400() {
        server.expect(requestTo(startsWith(BASE_URL + "/v2/stocks/snapshots")))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> client.fetchSnapshots(List.of("AAPL", "BAD!")))
                .isInstanceOf(InvalidSymbolsBatchException.class);
    }

    @Test
    void throwsProviderUnavailableOnServerError() {
        server.expect(requestTo(startsWith(BASE_URL + "/v2/stocks/snapshots")))
                .andRespond(withStatus(HttpStatus.BAD_GATEWAY));

        assertThatThrownBy(() -> client.fetchSnapshots(List.of("AAPL")))
                .isInstanceOf(ProviderUnavailableException.class);
    }
}
