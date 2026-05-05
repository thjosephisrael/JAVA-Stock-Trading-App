package com.joseph.trader.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class Formatters {
    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy  HH:mm");

    private Formatters() {
    }

    public static String currency(double value) {
        return String.format(Locale.US, "$%,.2f", value);
    }

    public static String signedCurrency(double value) {
        return (value >= 0 ? "+" : "-") + currency(Math.abs(value));
    }

    public static String signedPercent(double value) {
        return String.format(Locale.US, "%+.2f%%", value * 100.0);
    }

    public static String decimal(double value) {
        return String.format(Locale.US, "%,.2f", value);
    }

    public static String integer(long value) {
        return String.format(Locale.US, "%,d", value);
    }

    public static String timestamp(LocalDateTime value) {
        return value.format(TIMESTAMP_FORMATTER);
    }
}
