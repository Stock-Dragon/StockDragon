package com.stockdragon.libraries.instrumentsprovider.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.hamcrest.Matchers.startsWith;

class XtbInstrumentsClientTest {

    private static final String BASE_URL = "http://xtb.test/web-api/v3/languages/pl/branches/pl/instrument-specification";

    private MockRestServiceServer server;
    private XtbInstrumentsClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        client = new XtbInstrumentsClient(builder.build());
    }

    @Test
    void fetchesInstrumentCounts() {
        server.expect(requestTo(startsWith(BASE_URL)))
                .andExpect(method(HttpMethod.GET))
                .andExpect(queryParam("pageSize", "1"))
                .andRespond(withSuccess("""
                        {"instrumentCounts":{"cashstocks":7371,"forex":69},"items":[]}
                        """, MediaType.APPLICATION_JSON));

        assertThat(client.fetchInstrumentCounts()).containsEntry("cashstocks", 7371).containsEntry("forex", 69);
    }

    @Test
    void fetchesPageOfType() {
        server.expect(requestTo(startsWith(BASE_URL)))
                .andExpect(queryParam("pageSize", "500"))
                .andExpect(queryParam("page", "2"))
                .andExpect(queryParam("typeSlug", "cashstocks"))
                .andRespond(withSuccess("""
                        {"instrumentCounts":{"cashstocks":7371},"items":[{
                          "symbol":"AAPL.US","name":"AAPL.US","companyName":"Apple Inc","typeSlug":"cashstocks",
                          "instrumentByBranchSlug":"apple","instrumentCountrySymbol":"US",
                          "isFractionalSharesOfferAvailable":true,"closeOnly":false,
                          "spreads":{"swap_point_standard":"-0.02%","min_spread_standard":"8"},
                          "someNewField":"ignored"
                        }]}
                        """, MediaType.APPLICATION_JSON));

        var page = client.fetchPage("cashstocks", 2, 500);

        assertThat(page.items()).hasSize(1);
        var instrument = page.items().getFirst();
        assertThat(instrument.symbol()).isEqualTo("AAPL.US");
        assertThat(instrument.instrumentByBranchSlug()).isEqualTo("apple");
        assertThat(instrument.instrumentCountrySymbol()).isEqualTo("US");
        assertThat(instrument.isFractionalSharesOfferAvailable()).isTrue();
        assertThat(instrument.spreads().swapPointStandard()).isEqualTo("-0.02%");
        assertThat(instrument.spreads().minSpreadStandard()).isEqualTo("8");
        assertThat(instrument.spreads().spreadTargetStandard()).isNull();
    }

    @Test
    void returnsEmptyPageWhenItemsMissing() {
        server.expect(requestTo(startsWith(BASE_URL)))
                .andRespond(withSuccess("{\"instrumentCounts\":{}}", MediaType.APPLICATION_JSON));

        assertThat(client.fetchPage("cashstocks", 1, 500).items()).isEmpty();
    }

    @Test
    void throwsOnServerError() {
        server.expect(requestTo(startsWith(BASE_URL)))
                .andRespond(withStatus(HttpStatus.BAD_GATEWAY));

        assertThatThrownBy(() -> client.fetchPage("cashstocks", 1, 500))
                .isInstanceOf(HttpServerErrorException.class);
    }
}
