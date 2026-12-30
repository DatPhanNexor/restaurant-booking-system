package com.restaurant.booking.notification.internal;

import com.restaurant.booking.auth.CustomUserDetails;
import com.restaurant.booking.notification.NotificationService;
import com.restaurant.booking.shared.web.GlobalModelContributor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

@Component
public class NotificationGlobalModelContributor implements GlobalModelContributor {

    private final NotificationService notificationService;

    public NotificationGlobalModelContributor(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public void contribute(Model model, HttpServletRequest request, Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails principal) {
            model.addAttribute("unreadNotificationCount", notificationService.countUnread(principal.getUserId()));
        }
    }
}
