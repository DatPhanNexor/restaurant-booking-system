package com.restaurant.booking.payment.internal;

import com.restaurant.booking.auth.CustomUserDetails;
import com.restaurant.booking.order.FoodOrder;
import com.restaurant.booking.order.FoodOrderService;
import com.restaurant.booking.payment.Payment;
import com.restaurant.booking.payment.PaymentMethod;
import com.restaurant.booking.payment.PaymentService;
import com.restaurant.booking.payment.dto.VnpayCheckoutResult;
import com.restaurant.booking.payment.dto.VnpayIpnResponse;
import com.restaurant.booking.payment.dto.VnpayReturnView;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

@Controller
public class PaymentController {

    private final PaymentService paymentService;
    private final FoodOrderService foodOrderService;

    public PaymentController(PaymentService paymentService, FoodOrderService foodOrderService) {
        this.paymentService = paymentService;
        this.foodOrderService = foodOrderService;
    }

    @GetMapping("/orders/{orderId}/payment")
    public String paymentSelection(
            @PathVariable Long orderId,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model) {
        FoodOrder order = foodOrderService.getOrderDetailForUser(orderId, principal.getUserId(), principal.isAdmin());
        List<Payment> payments = paymentService.getPaymentsForOrder(orderId);
        boolean alreadyPaid = paymentService.hasPaidPaymentForOrder(orderId);

        model.addAttribute("order", order);
        model.addAttribute("payments", payments);
        model.addAttribute("alreadyPaid", alreadyPaid);
        model.addAttribute("vnpayConfigured", paymentService.isVnpaySandboxConfigured());
        model.addAttribute("vnpayExpireMinutes", paymentService.getVnpayExpireMinutes());
        return "payment/select";
    }

    @PostMapping("/orders/{orderId}/payment")
    public String initiatePayment(
            @PathVariable Long orderId,
            @RequestParam PaymentMethod paymentMethod,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            if (paymentMethod == PaymentMethod.PAY_AT_RESTAURANT) {
                Payment payment = paymentService.initiatePayAtRestaurant(principal.getUserId(), orderId);
                redirectAttributes.addFlashAttribute("successMessage",
                        "Đã ghi nhận phương thức thanh toán tại nhà hàng cho giao dịch " + payment.getTransactionReference() + ".");
                return "redirect:/payments/" + payment.getId();
            }

            if (paymentMethod == PaymentMethod.VNPAY_SANDBOX) {
                String clientIp = extractClientIp(request);
                VnpayCheckoutResult checkout = paymentService.initiateVnpaySandbox(
                        principal.getUserId(),
                        orderId,
                        clientIp,
                        LocaleContextHolder.getLocale()
                );
                return "redirect:" + checkout.redirectUrl();
            }

            redirectAttributes.addFlashAttribute("errorMessage", "Phương thức thanh toán không được hỗ trợ.");
            return "redirect:/orders/" + orderId + "/payment";
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/orders/" + orderId + "/payment";
        }
    }

    @GetMapping("/payments")
    public String paymentHistory(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        model.addAttribute("payments", paymentService.getCustomerPayments(principal.getUserId()));
        return "payment/history";
    }

    @GetMapping("/payments/{id}")
    public String paymentDetail(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model) {
        Payment payment = paymentService.getPaymentDetailForUser(id, principal.getUserId(), principal.isAdmin());
        model.addAttribute("payment", payment);
        model.addAttribute("vnpayConfigured", paymentService.isVnpaySandboxConfigured());
        return "payment/result";
    }

    @GetMapping("/payments/vnpay/return")
    public String vnpayReturn(@RequestParam Map<String, String> queryParams, Model model) {
        VnpayReturnView view = paymentService.handleVnpayReturn(queryParams);
        model.addAttribute("returnView", view);
        model.addAttribute("payment", view.payment());
        model.addAttribute("vnpayConfigured", paymentService.isVnpaySandboxConfigured());
        return "payment/result";
    }

    @GetMapping("/payments/vnpay/ipn")
    @ResponseBody
    public ResponseEntity<VnpayIpnResponse> vnpayIpn(@RequestParam Map<String, String> queryParams) {
        VnpayIpnResponse response = paymentService.processVnpayIpn(queryParams);
        return ResponseEntity.ok(response);
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
