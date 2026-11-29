package com.stockdragon.libraries.instrumentsprovider.util;

import java.util.regex.Pattern;

public final class SecurityIdentifiers {

    private static final Pattern ISIN_FORMAT = Pattern.compile("^[A-Z]{2}[A-Z0-9]{9}\\d$");

    private SecurityIdentifiers() {
    }

    public static boolean isValidIsin(String isin) {
        return isin != null
                && ISIN_FORMAT.matcher(isin).matches()
                && isinCheckDigit(isin.substring(0, 11)) == Character.getNumericValue(isin.charAt(11));
    }

    private static int isinCheckDigit(String body) {
        StringBuilder digits = new StringBuilder();
        for (char c : body.toCharArray()) {
            digits.append(Character.getNumericValue(c));
        }
        int sum = 0;
        for (int i = 0; i < digits.length(); i++) {
            int digit = digits.charAt(digits.length() - 1 - i) - '0';
            if (i % 2 == 0) {
                digit *= 2;
            }
            sum += digit / 10 + digit % 10;
        }
        return (10 - sum % 10) % 10;
    }
}
