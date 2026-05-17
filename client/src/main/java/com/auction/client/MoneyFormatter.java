package com.auction.client;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

public final class MoneyFormatter {
    private static final DecimalFormat FORMATTER = createFormatter();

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

    private static DecimalFormat createFormatter() {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator('.');
        DecimalFormat formatter = new DecimalFormat("#,##0", symbols);
        formatter.setGroupingUsed(true);
        return formatter;
    }
}
