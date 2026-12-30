package com.restaurant.booking.auth.internal;

import com.restaurant.booking.auth.AuthService;
import com.restaurant.booking.auth.CustomUserDetails;
import com.restaurant.booking.auth.ProfileStatsContributor;
import com.restaurant.booking.auth.ProfileUpdateRequest;
import com.restaurant.booking.auth.RegisterRequest;
import com.restaurant.booking.auth.User;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class AuthController {

    private final AuthService authService;
    private final List<ProfileStatsContributor> profileStatsContributors;
    private final boolean demoSeedEnabled;

    public AuthController(
            AuthService authService,
            List<ProfileStatsContributor> profileStatsContributors,
            @Value("${app.demo-seed.enabled:true}") boolean demoSeedEnabled) {
        this.authService = authService;
        this.profileStatsContributors = profileStatsContributors;
        this.demoSeedEnabled = demoSeedEnabled;
    }

    @GetMapping("/login")
    public String loginPage(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        if (principal != null) {
            return "redirect:/";
        }
        model.addAttribute("demoSeedEnabled", demoSeedEnabled);
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        if (principal != null) {
            return "redirect:/";
        }
        model.addAttribute("registerRequest", new RegisterRequest());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(
            @Valid @ModelAttribute("registerRequest") RegisterRequest request,
            BindingResult bindingResult,
            HttpServletResponse response,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return "auth/register";
        }
        try {
            authService.registerCustomer(request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đăng ký tài khoản thành công! Mời bạn đăng nhập để đặt bàn.");
            return "redirect:/login";
        } catch (BusinessRuleException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/register";
        }
    }

    @GetMapping("/profile")
    public String profilePage(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        User user = authService.getUserById(principal.getUserId());
        ProfileUpdateRequest form = new ProfileUpdateRequest();
        form.setFullName(user.getFullName());
        form.setPhone(user.getPhone());

        model.addAttribute("user", user);
        model.addAttribute("profileForm", form);
        contributeProfileStats(user.getId(), model);
        return "auth/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @ModelAttribute("profileForm") ProfileUpdateRequest request,
            BindingResult bindingResult,
            HttpServletResponse response,
            Model model,
            RedirectAttributes redirectAttributes) {
        User user = authService.getUserById(principal.getUserId());
        if (bindingResult.hasErrors()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("user", user);
            contributeProfileStats(user.getId(), model);
            return "auth/profile";
        }

        authService.updateProfile(principal.getUserId(), request);
        redirectAttributes.addFlashAttribute("successMessage", "Cập nhật hồ sơ cá nhân thành công.");
        return "redirect:/profile";
    }

    private void contributeProfileStats(Long userId, Model model) {
        model.addAttribute("reservationCount", 0);
        for (ProfileStatsContributor contributor : profileStatsContributors) {
            contributor.contributeProfileStats(userId, model);
        }
    }
}
