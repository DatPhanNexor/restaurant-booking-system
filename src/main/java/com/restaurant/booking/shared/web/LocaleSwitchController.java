package com.restaurant.booking.shared.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.LocaleResolver;

import java.util.Locale;

/**
 * Safe language switcher supporting VI and EN with strict open-redirect protection.
 */
@Controller
public class LocaleSwitchController {

    private final LocaleResolver localeResolver;

    public LocaleSwitchController(LocaleResolver localeResolver) {
        this.localeResolver = localeResolver;
    }

    @GetMapping("/locale")
    public String switchLocale(
            @RequestParam(name = "lang", defaultValue = "vi") String lang,
            @RequestParam(name = "returnUrl", defaultValue = "/") String returnUrl,
            HttpServletRequest request,
            HttpServletResponse response) {
        Locale targetLocale = "en".equalsIgnoreCase(lang)
                ? Locale.ENGLISH
                : Locale.forLanguageTag("vi");

        localeResolver.setLocale(request, response, targetLocale);
        return "redirect:" + sanitizeReturnUrl(returnUrl);
    }

    static String sanitizeReturnUrl(String candidate) {
        if (candidate == null || candidate.isBlank()) {
            return "/";
        }
        String trimmed = candidate.trim();
        if (!trimmed.startsWith("/") || trimmed.startsWith("//") || trimmed.startsWith("/\\")) {
            return "/";
        }
        if (trimmed.contains("\r") || trimmed.contains("\n") || trimmed.contains("\\") || trimmed.contains("://")) {
            return "/";
        }
        return trimmed;
    }
}
