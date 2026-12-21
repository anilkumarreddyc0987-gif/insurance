package com.insurance.application.util;

import java.util.Locale;

/** Turns enum constants such as UNDER_REVIEW into text for people, such as "Under review". */
public final class Labels {

    private Labels() {
    }

    public static String of(Enum<?> value) {
        if (value == null) {
            return "";
        }
        String text = value.name().replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
