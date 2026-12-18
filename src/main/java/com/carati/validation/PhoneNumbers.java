package com.carati.validation;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Turns what people type ("010 0123 4567", "+20 100-123-4567", "00201001234567") into one
 * international form (E.164), for example +201001234567. Egyptian local numbers get +20.
 */
public final class PhoneNumbers {

    private static final Pattern E164 = Pattern.compile("^\\+[1-9][0-9]{7,14}$");

    private PhoneNumbers() {
    }

    public static Optional<String> normalize(String raw) {
        if (raw == null) return Optional.empty();
        String s = raw.trim().replaceAll("[\\s\\-().]", "");
        if (s.startsWith("00")) s = "+" + s.substring(2);
        else if (s.matches("^0[0-9]{10}$")) s = "+20" + s.substring(1);      // Egyptian mobile: 01xxxxxxxxx
        else if (s.matches("^20[0-9]{10}$")) s = "+" + s;
        return E164.matcher(s).matches() ? Optional.of(s) : Optional.empty();
    }
}
