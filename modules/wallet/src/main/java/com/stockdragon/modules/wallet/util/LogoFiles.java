package com.stockdragon.modules.wallet.util;

public final class LogoFiles {

    private static final String SVG_EXTENSION = ".svg";
    private static final String PNG_EXTENSION = ".png";

    private LogoFiles() {
    }

    public static String svgFileId(String logoFileId) {
        return logoFileId + SVG_EXTENSION;
    }

    public static String pngFileId(String logoFileId) {
        return logoFileId + PNG_EXTENSION;
    }
}
