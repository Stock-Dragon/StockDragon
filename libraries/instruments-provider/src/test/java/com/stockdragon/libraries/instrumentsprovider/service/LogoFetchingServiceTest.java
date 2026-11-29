package com.stockdragon.libraries.instrumentsprovider.service;

import com.stockdragon.libraries.instrumentsprovider.exception.LogoConversionException;
import com.stockdragon.libraries.instrumentsprovider.util.SvgToPngConverter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class LogoFetchingServiceTest {

    private static final String BASE_URL = "http://logos.test";
    private static final byte[] SVG = "<svg/>".getBytes(StandardCharsets.UTF_8);
    private static final byte[] PNG = {1, 2, 3};

    private final SvgToPngConverter converter = mock(SvgToPngConverter.class);
    private MockRestServiceServer server;
    private LogoFetchingService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        service = new LogoFetchingService(builder.build(), converter);
    }

    @Test
    void fetchesLogoUnderNormalizedName() {
        server.expect(requestTo(BASE_URL + "/brk_b.us.svg"))
                .andRespond(withSuccess(SVG, MediaType.valueOf("image/svg+xml")));
        when(converter.convertSvgToPng(SVG)).thenReturn(PNG);

        var logos = service.getLogos("BRK.B.US").orElseThrow();

        assertThat(logos.logoSvg()).isEqualTo(SVG);
        assertThat(logos.logoPng()).isEqualTo(PNG);
    }

    @Test
    void returnsEmptyWhenLogoMissing() {
        server.expect(requestTo(BASE_URL + "/aapl_us.svg")).andRespond(withStatus(HttpStatus.FORBIDDEN));

        assertThat(service.getLogos("AAPL.US")).isEmpty();
    }

    @Test
    void keepsSvgWhenPngConversionFails() {
        server.expect(requestTo(BASE_URL + "/aapl_us.svg"))
                .andRespond(withSuccess(SVG, MediaType.valueOf("image/svg+xml")));
        when(converter.convertSvgToPng(any()))
                .thenThrow(new LogoConversionException("broken", new RuntimeException()));

        var logos = service.getLogos("AAPL.US").orElseThrow();

        assertThat(logos.logoSvg()).isEqualTo(SVG);
        assertThat(logos.logoPng()).isNull();
    }

    @Test
    void throwsOnUnexpectedStatus() {
        server.expect(requestTo(BASE_URL + "/aapl_us.svg")).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThatThrownBy(() -> service.getLogos("AAPL.US")).isInstanceOf(IllegalStateException.class);
    }
}
