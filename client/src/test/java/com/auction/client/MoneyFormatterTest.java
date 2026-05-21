package com.auction.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MoneyFormatterTest {

    @Test
    void formatUsesVietnameseGroupingSeparator() {
        assertEquals("1.234.568", MoneyFormatter.format(1234567.89));
    }

    @Test
    void formatVndAppendsCurrencySuffix() {
        assertEquals("50.000 VND", MoneyFormatter.formatVnd(50000));
    }

    @Test
    void formatCompactVndUsesTrieuAndTy() {
        assertEquals("100 triệu", MoneyFormatter.formatCompactVnd(100_000_000));
        assertEquals("1,25 tỷ", MoneyFormatter.formatCompactVnd(1_250_000_000));
        assertEquals("950.000 VND", MoneyFormatter.formatCompactVnd(950_000));
    }
}

