package com.restaurant.booking.order.internal;

import com.restaurant.booking.auth.CustomUserDetails;
import com.restaurant.booking.order.CartService;
import com.restaurant.booking.order.CartView;
import com.restaurant.booking.reservation.Reservation;
import com.restaurant.booking.reservation.ReservationService;
import com.restaurant.booking.reservation.ReservationStatus;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/cart")
public class CartController {

    private final CartService cartService;
    private final ReservationService reservationService;

    public CartController(CartService cartService, ReservationService reservationService) {
        this.cartService = cartService;
        this.reservationService = reservationService;
    }

    @GetMapping
    public String viewCart(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) Long reservationId,
            HttpSession session,
            Model model) {
        CartView cart = cartService.buildCartView(session);
        String submissionToken = cartService.ensureSubmissionToken(session);

        List<Reservation> eligibleReservations = List.of();
        if (principal != null) {
            eligibleReservations = reservationService.getCustomerReservations(principal.getUserId()).stream()
                    .filter(r -> ReservationStatus.ACTIVE_STATUSES.contains(r.getStatus()))
                    .toList();
        }

        model.addAttribute("cart", cart);
        model.addAttribute("eligibleReservations", eligibleReservations);
        model.addAttribute("selectedReservationId", reservationId);
        model.addAttribute("submissionToken", submissionToken);
        return "order/cart";
    }

    @PostMapping("/add")
    public String addToCart(
            @RequestParam Long menuItemId,
            @RequestParam(defaultValue = "1") int quantity,
            @RequestParam(required = false) String redirectTo,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        try {
            cartService.addItem(session, menuItemId, quantity);
            redirectAttributes.addFlashAttribute("successMessage", "Đã thêm món ăn vào giỏ đặt món.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return safeRedirect(redirectTo, "/menu");
    }

    @PostMapping("/update")
    public String updateQuantity(
            @RequestParam Long menuItemId,
            @RequestParam int quantity,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        try {
            cartService.updateQuantity(session, menuItemId, quantity);
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật số lượng món trong giỏ.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/cart";
    }

    @PostMapping("/remove")
    public String removeItem(
            @RequestParam Long menuItemId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        cartService.removeItem(session, menuItemId);
        redirectAttributes.addFlashAttribute("infoMessage", "Đã xóa món khỏi giỏ đặt món.");
        return "redirect:/cart";
    }

    @PostMapping("/clear")
    public String clearCart(HttpSession session, RedirectAttributes redirectAttributes) {
        cartService.clear(session);
        redirectAttributes.addFlashAttribute("infoMessage", "Đã làm trống giỏ đặt món.");
        return "redirect:/cart";
    }

    private String safeRedirect(String target, String fallback) {
        if (target == null || target.isBlank()) {
            return "redirect:" + fallback;
        }
        if (target.startsWith("/") && !target.startsWith("//")) {
            return "redirect:" + target;
        }
        return "redirect:" + fallback;
    }
}
