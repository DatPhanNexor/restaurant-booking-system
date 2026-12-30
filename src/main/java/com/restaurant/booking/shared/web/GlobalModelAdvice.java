package com.restaurant.booking.shared.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@ControllerAdvice
public class GlobalModelAdvice {

    private final List<GlobalModelContributor> contributors;

    public GlobalModelAdvice(List<GlobalModelContributor> contributors) {
        this.contributors = contributors;
    }

    /**
     * Eagerly resolves Spring Security's deferred CSRF token BEFORE Thymeleaf begins streaming HTML,
     * preventing Tomcat from committing response headers prior to session creation on pages with POST forms.
     */
    @ModelAttribute("resolvedCsrfToken")
    public CsrfToken eagerCsrfToken(CsrfToken csrfToken) {
        if (csrfToken != null) {
            csrfToken.getToken();
        }
        return csrfToken;
    }

    @ModelAttribute
    public void populateModuleAttributes(Model model, HttpServletRequest request, Authentication authentication) {
        model.addAttribute("currentUser", null);
        model.addAttribute("unreadNotificationCount", 0L);
        model.addAttribute("cartItemCount", 0);
        for (GlobalModelContributor contributor : contributors) {
            contributor.contribute(model, request, authentication);
        }
    }

    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request != null ? request.getRequestURI() : "/";
    }

    @ModelAttribute("currentReturnUrl")
    public String currentReturnUrl(HttpServletRequest request) {
        if (request == null) {
            return "/";
        }
        String uri = request.getRequestURI();
        String query = request.getQueryString();
        if (query == null || query.isBlank()) {
            return LocaleSwitchController.sanitizeReturnUrl(uri);
        }
        String filteredQuery = Arrays.stream(query.split("&"))
                .filter(p -> !p.isBlank() && !p.startsWith("lang="))
                .collect(Collectors.joining("&"));
        String combined = filteredQuery.isEmpty() ? uri : uri + "?" + filteredQuery;
        return LocaleSwitchController.sanitizeReturnUrl(combined);
    }

    @ModelAttribute("currentLang")
    public String currentLang() {
        Locale locale = LocaleContextHolder.getLocale();
        return (locale != null && "en".equalsIgnoreCase(locale.getLanguage())) ? "en" : "vi";
    }
}
