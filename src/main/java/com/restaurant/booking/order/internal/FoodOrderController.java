package com.restaurant.booking.order.internal;

import com.restaurant.booking.auth.CustomUserDetails;
import com.restaurant.booking.order.CartService;
import com.restaurant.booking.order.FoodOrder;
import com.restaurant.booking.order.FoodOrderService;
import com.restaurant.booking.order.OrderDetailContributor;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/orders")
public class FoodOrderController {

    private final FoodOrderService foodOrderService;
    private final CartService cartService;
    private final List<OrderDetailContributor> detailContributors;

    public FoodOrderController(
            FoodOrderService foodOrderService,
            CartService cartService,
            List<OrderDetailContributor> detailContributors) {
        this.foodOrderService = foodOrderService;
        this.cartService = cartService;
        this.detailContributors = detailContributors;
    }

    @PostMapping
    public String submitOrder(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) Long reservationId,
            @RequestParam(required = false) String note,
            @RequestParam(required = false) String submissionToken,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        Map<Long, Integer> rawItems = cartService.getRawItems(session);
        try {
            FoodOrder created = foodOrderService.placeOrder(
                    principal.getUserId(),
                    reservationId,
                    rawItems,
                    note,
                    submissionToken
            );
            cartService.clear(session);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Gửi đơn đặt món thành công! Mã đơn món của bạn là " + created.getOrderCode() + ".");
            return "redirect:/orders/" + created.getId() + "?created=true";
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/cart" + (reservationId != null ? "?reservationId=" + reservationId : "");
        }
    }

    @GetMapping("/history")
    public String orderHistory(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        model.addAttribute("orders", foodOrderService.getCustomerOrders(principal.getUserId()));
        return "order/history";
    }

    @GetMapping("/{id}")
    public String orderDetail(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean created,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model) {
        FoodOrder order = foodOrderService.getOrderDetailForUser(id, principal.getUserId(), principal.isAdmin());
        boolean isOwner = order.getReservation().getUser().getId().equals(principal.getUserId());

        model.addAttribute("order", order);
        model.addAttribute("payments", List.of());
        boolean alreadyPaid = false;
        for (OrderDetailContributor contributor : detailContributors) {
            if (contributor.contributeOrderDetail(id, model)) {
                alreadyPaid = true;
            }
        }
        model.addAttribute("alreadyPaid", alreadyPaid);
        model.addAttribute("justCreated", created);
        model.addAttribute("canCancel", isOwner && order.getStatus().isCancellableByCustomer() && !alreadyPaid);
        return "order/detail";
    }

    @PostMapping("/{id}/cancel")
    public String cancelOrder(
            @PathVariable Long id,
            @RequestParam(defaultValue = "history") String redirectTo,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            FoodOrder cancelled = foodOrderService.cancelOrderByCustomer(id, principal.getUserId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã hủy đơn đặt món #" + cancelled.getOrderCode() + ".");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "detail".equals(redirectTo) ? "redirect:/orders/" + id : "redirect:/orders/history";
    }
}
