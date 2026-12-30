package com.restaurant.booking.order.internal;

import com.restaurant.booking.order.CartService;
import com.restaurant.booking.shared.web.GlobalModelContributor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

@Component
public class CartGlobalModelContributor implements GlobalModelContributor {

    private final CartService cartService;

    public CartGlobalModelContributor(CartService cartService) {
        this.cartService = cartService;
    }

    @Override
    public void contribute(Model model, HttpServletRequest request, Authentication authentication) {
        if (request == null) {
            return;
        }
        HttpSession session = request.getSession(false);
        model.addAttribute("cartItemCount", cartService.getTotalQuantity(session));
    }
}
