package com.auction.client;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

public final class MoneyFormatter {
    private static final double ONE_MILLION = 1_000_000d;
    private static final double ONE_BILLION = 1_000_000_000d;
    private static final DecimalFormat FORMATTER = createFormatter();
    private static final DecimalFormat COMPACT_FORMATTER = createCompactFormatter();

    private MoneyFormatter() {
    }

    public static String format(double amount) {
        synchronized (FORMATTER) {
            return FORMATTER.format(amount);
        }
    }

    public static String formatVnd(double amount) {
        return format(amount) + " VND";
    }

    public static String formatCompactVnd(double amount) {
        if (amount >= ONE_BILLION) {
            return formatCompact(amount / ONE_BILLION) + " tỷ";
        }
        if (amount >= ONE_MILLION) {
            return formatCompact(amount / ONE_MILLION) + " triệu";
        }
        return formatVnd(amount);
    }

    private static String formatCompact(double amount) {
        synchronized (COMPACT_FORMATTER) {
            return COMPACT_FORMATTER.format(amount);
        }
    }

    private static DecimalFormat createFormatter() {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator('.');
        DecimalFormat formatter = new DecimalFormat("#,##0", symbols);
        formatter.setGroupingUsed(true);
        return formatter;
    }

    private static DecimalFormat createCompactFormatter() {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setDecimalSeparator(',');
        DecimalFormat formatter = new DecimalFormat("0.##", symbols);
        formatter.setGroupingUsed(false);
        return formatter;
    }
}
