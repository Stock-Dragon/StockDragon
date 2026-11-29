package com.stockdragon.libraries.instrumentsprovider.util;

import com.stockdragon.libraries.instrumentsprovider.exception.LogoConversionException;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SvgToPngConverterTest {

    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G'};

    private final SvgToPngConverter converter = new SvgToPngConverter();

    @Test
    void convertsSvgToPng() {
        byte[] svg = """
                <svg xmlns="http://www.w3.org/2000/svg" width="10" height="10">
                  <rect width="10" height="10" fill="red"/>
                </svg>
                """.getBytes(StandardCharsets.UTF_8);

        assertThat(converter.convertSvgToPng(svg)).startsWith(PNG_SIGNATURE);
    }

    @Test
    void rendersSmallSvgInDisplayResolution() throws IOException {
        byte[] svg = """
                <svg xmlns="http://www.w3.org/2000/svg" width="40" height="40" viewBox="0 0 40 40">
                  <circle cx="20" cy="20" r="20" fill="blue"/>
                </svg>
                """.getBytes(StandardCharsets.UTF_8);

        var image = ImageIO.read(new ByteArrayInputStream(converter.convertSvgToPng(svg)));

        assertThat(image.getWidth()).isEqualTo(256);
        assertThat(image.getHeight()).isEqualTo(256);
    }

    @Test
    void rejectsEmptyInput() {
        assertThatThrownBy(() -> converter.convertSvgToPng(new byte[0]))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void wrapsConversionFailure() {
        byte[] notSvg = "<html>Forbidden</html>".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> converter.convertSvgToPng(notSvg))
                .isInstanceOf(LogoConversionException.class)
                .hasCauseInstanceOf(Exception.class);
    }
}
