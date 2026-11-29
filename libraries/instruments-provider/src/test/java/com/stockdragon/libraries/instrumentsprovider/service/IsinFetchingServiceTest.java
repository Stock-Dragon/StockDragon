package com.stockdragon.libraries.instrumentsprovider.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class IsinFetchingServiceTest {

    private static final String BASE_URL = "http://xtb.test";
    private static final String APPLE_URL = BASE_URL + "/pl/akcje/apple";

    private MockRestServiceServer server;
    private IsinFetchingService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        service = new IsinFetchingService(builder.build());
    }

    private void respondWithIsin(String isin) {
        server.expect(requestTo(APPLE_URL)).andRespond(withSuccess("""
                <div><p>Symbol</p><p>AAPL.US</p></div>
                <div>
                  <p>ISIN</p>
                  <p> %s </p>
                </div>
                """.formatted(isin), MediaType.TEXT_HTML));
    }

    @Test
    void extractsIsinFromInstrumentPage() {
        respondWithIsin("US0378331005");

        assertThat(service.getIsin("apple")).contains("US0378331005");
    }

    @Test
    void returnsEmptyWhenPageShowsNoIsin() {
        respondWithIsin("-");

        assertThat(service.getIsin("apple")).isEmpty();
    }

    @Test
    void rejectsIsinWithInvalidCheckDigit() {
        respondWithIsin("US0378331006");

        assertThat(service.getIsin("apple")).isEmpty();
    }

    @Test
    void returnsEmptyWhenPageHasNoIsinSection() {
        server.expect(requestTo(APPLE_URL)).andRespond(withSuccess("<p>Apple</p>", MediaType.TEXT_HTML));

        assertThat(service.getIsin("apple")).isEmpty();
    }

    @Test
    void returnsEmptyWhenPageMissing() {
        server.expect(requestTo(APPLE_URL)).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThat(service.getIsin("apple")).isEmpty();
    }

    @Test
    void throwsOnUnexpectedStatus() {
        server.expect(requestTo(APPLE_URL)).andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> service.getIsin("apple")).isInstanceOf(IllegalStateException.class);
    }
}
