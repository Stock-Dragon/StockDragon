package com.stockdragon.libraries.instrumentsprovider.util;

import com.stockdragon.libraries.instrumentsprovider.exception.LogoConversionException;
import org.apache.batik.transcoder.TranscoderException;
import org.apache.batik.transcoder.TranscoderInput;
import org.apache.batik.transcoder.TranscoderOutput;
import org.apache.batik.transcoder.image.PNGTranscoder;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Service
public class SvgToPngConverter {

    private static final float PNG_WIDTH = 256f;

    private static final String ERROR_NOT_VALID_INPUT = "Converter input invalid";
    private static final String ERROR_CONVERSION_ERROR = "Error during conversion from SVG to PNG";

    public byte[] convertSvgToPng(byte[] svgBytes) {
        validateInput(svgBytes);
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(svgBytes);
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            TranscoderInput input = new TranscoderInput(inputStream);
            TranscoderOutput output = new TranscoderOutput(outputStream);
            PNGTranscoder transcoder = new PNGTranscoder();
            transcoder.addTranscodingHint(PNGTranscoder.KEY_WIDTH, PNG_WIDTH);
            transcoder.transcode(input, output);
            outputStream.flush();
            return outputStream.toByteArray();
        } catch (TranscoderException | IOException | RuntimeException e) {
            throw new LogoConversionException(ERROR_CONVERSION_ERROR, e);
        }
    }

    private void validateInput(byte[] svgBytes) {
        if (svgBytes == null || svgBytes.length == 0) {
            throw new IllegalArgumentException(ERROR_NOT_VALID_INPUT);
        }
    }
}
