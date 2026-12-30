package com.restaurant.booking.auth.internal;

import com.restaurant.booking.auth.CustomUserDetails;
import com.restaurant.booking.shared.web.GlobalModelContributor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

@Component
public class AuthGlobalModelContributor implements GlobalModelContributor {

    @Override
    public void contribute(Model model, HttpServletRequest request, Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails userDetails) {
            model.addAttribute("currentUser", userDetails);
        }
    }
}
