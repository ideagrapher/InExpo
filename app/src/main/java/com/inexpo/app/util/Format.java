package com.inexpo.app.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Money and date helpers. Plain Java, so it can be unit tested. */
public final class Format {
    private Format() { }

    public static String money(long paise) {
        NumberFormat f = NumberFormat.getNumberInstance(new Locale("en", "IN"));
        f.setMaximumFractionDigits(2);
        return (paise < 0 ? "−₹" : "₹") + f.format(BigDecimal.valueOf(Math.abs(paise), 2));
    }

    /** "12.50" becomes 1250. Returns -1 for anything that is not a positive amount. */
    public static long parsePaise(String s) {
        if (s == null || !s.trim().matches("\\d{1,9}(\\.\\d{1,2})?")) return -1;
        long v = new BigDecimal(s.trim()).movePointRight(2).longValueExact();
        return v > 0 ? v : -1;
    }

    public static LocalDateTime dateTime(long millis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault());
    }

    public static long millis(LocalDateTime t) {
        return t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    public static long startOfDay(LocalDate d) { return millis(d.atStartOfDay()); }

    public static long endOfDay(LocalDate d) { return startOfDay(d.plusDays(1)) - 1; }

    public static String date(LocalDate d) {
        return d.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));
    }

    public static String dateTimeText(long millis) {
        return dateTime(millis).format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"));
    }

    /** First day covered by the Home filter chips: 1D, 1W, 1M, 6M, 1Y. */
    public static LocalDate rangeStart(String range, LocalDate today) {
        switch (range) {
            case "1D": return today;
            case "1W": return today.minusDays(6);
            case "6M": return today.minusMonths(6).plusDays(1);
            case "1Y": return today.minusYears(1).plusDays(1);
            default:   return today.minusMonths(1).plusDays(1);
        }
    }
}
