package com.restaurant.booking.shared.util;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Locale-aware display formatter for VND currency (without currency conversion) and dates/times.
 */
@Component("fmt")
public class FormatHelper {

    private static final DateTimeFormatter DATE_VI = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_EN = DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DATETIME_VI = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATETIME_EN = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm", Locale.ENGLISH);

    public String vnd(BigDecimal amount, Locale locale) {
        if (amount == null) {
            return isEnglish(locale) ? "0 VND" : "0 ₫";
        }
        if (isEnglish(locale)) {
            NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
            nf.setMaximumFractionDigits(0);
            return nf.format(amount) + " VND";
        }
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
        nf.setMaximumFractionDigits(0);
        return nf.format(amount) + " ₫";
    }

    public String date(LocalDate value, Locale locale) {
        if (value == null) {
            return "";
        }
        return isEnglish(locale) ? value.format(DATE_EN) : value.format(DATE_VI);
    }

    public String dateTime(LocalDateTime value, Locale locale) {
        if (value == null) {
            return "";
        }
        return isEnglish(locale) ? value.format(DATETIME_EN) : value.format(DATETIME_VI);
    }

    private boolean isEnglish(Locale locale) {
        return locale != null && "en".equalsIgnoreCase(locale.getLanguage());
    }
}
