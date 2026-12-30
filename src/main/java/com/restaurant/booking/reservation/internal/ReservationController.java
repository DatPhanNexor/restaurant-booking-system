package com.restaurant.booking.reservation.internal;

import com.restaurant.booking.auth.CustomUserDetails;
import com.restaurant.booking.diningtable.DiningTable;
import com.restaurant.booking.diningtable.DiningTableService;
import com.restaurant.booking.reservation.CreateReservationRequest;
import com.restaurant.booking.reservation.Reservation;
import com.restaurant.booking.reservation.ReservationDetailContributor;
import com.restaurant.booking.reservation.ReservationService;
import com.restaurant.booking.reservation.ReservationStatus;
import com.restaurant.booking.restaurant.Restaurant;
import com.restaurant.booking.restaurant.RestaurantService;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import com.restaurant.booking.shared.exception.ReservationConflictException;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/reservations")
public class ReservationController {

    private final ReservationService reservationService;
    private final DiningTableService diningTableService;
    private final RestaurantService restaurantService;
    private final List<ReservationDetailContributor> detailContributors;
    private final Clock clock;

    public ReservationController(
            ReservationService reservationService,
            DiningTableService diningTableService,
            RestaurantService restaurantService,
            List<ReservationDetailContributor> detailContributors,
            Clock clock) {
        this.reservationService = reservationService;
        this.diningTableService = diningTableService;
        this.restaurantService = restaurantService;
        this.detailContributors = detailContributors;
        this.clock = clock;
    }

    @GetMapping("/new")
    public String showCreateForm(
            @RequestParam(required = false) Long tableId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime startTime,
            @RequestParam(required = false) Integer guestCount,
            Model model) {
        LocalDate today = LocalDate.now(clock);
        CreateReservationRequest form = new CreateReservationRequest();
        form.setDiningTableId(tableId);
        form.setReservationDate(date != null ? date : today.plusDays(1));
        form.setStartTime(startTime != null ? startTime : LocalTime.of(18, 0));
        form.setGuestCount(guestCount != null && guestCount > 0 ? guestCount : 2);

        populateFormModel(model, form);
        return "reservations/new";
    }

    @PostMapping
    public String createReservation(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @ModelAttribute("reservationRequest") CreateReservationRequest request,
            BindingResult bindingResult,
            HttpServletResponse response,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            populateFormModel(model, request);
            return "reservations/new";
        }

        try {
            Reservation created = reservationService.createReservation(principal.getUserId(), request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đặt bàn thành công! Mã đặt bàn của bạn là " + created.getReservationCode() + ".");
            return "redirect:/reservations/" + created.getId() + "?created=true";
        } catch (ReservationConflictException ex) {
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            model.addAttribute("errorMessage", ex.getMessage());
            populateFormModel(model, request);
            return "reservations/new";
        } catch (BusinessRuleException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("errorMessage", ex.getMessage());
            populateFormModel(model, request);
            return "reservations/new";
        }
    }

    @GetMapping("/history")
    public String history(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        Restaurant restaurant = restaurantService.getPrimaryRestaurantOrDefault();
        List<Reservation> reservations = reservationService.getCustomerReservations(principal.getUserId());
        Map<Long, Boolean> cancellableMap = reservations.stream()
                .collect(Collectors.toMap(
                        Reservation::getId,
                        r -> reservationService.canCustomerCancel(r, restaurant)
                ));

        model.addAttribute("reservations", reservations);
        model.addAttribute("cancellableMap", cancellableMap);
        return "reservations/history";
    }

    @GetMapping("/{id}")
    public String detail(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean created,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model) {
        Reservation reservation = reservationService.getReservationDetailForUser(
                id, principal.getUserId(), principal.isAdmin());
        Restaurant restaurant = restaurantService.getPrimaryRestaurantOrDefault();
        boolean isOwner = reservation.getUser().getId().equals(principal.getUserId());

        model.addAttribute("reservation", reservation);
        model.addAttribute("linkedOrders", List.of());
        for (ReservationDetailContributor contributor : detailContributors) {
            contributor.contributeReservationDetail(id, model);
        }
        model.addAttribute("justCreated", created);
        model.addAttribute("canOrderFood", isOwner && ReservationStatus.ACTIVE_STATUSES.contains(reservation.getStatus()));
        model.addAttribute("canCancel", isOwner && reservationService.canCustomerCancel(reservation, restaurant));
        return "reservations/detail";
    }

    @PostMapping("/{id}/cancel")
    public String cancel(
            @PathVariable Long id,
            @RequestParam(required = false) String reason,
            @RequestParam(defaultValue = "history") String redirectTo,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            Reservation cancelled = reservationService.cancelReservationByCustomer(
                    id, principal.getUserId(), reason);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã hủy đơn đặt bàn #" + cancelled.getReservationCode() + ".");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "detail".equals(redirectTo)
                ? "redirect:/reservations/" + id
                : "redirect:/reservations/history";
    }

    private void populateFormModel(Model model, CreateReservationRequest form) {
        Restaurant restaurant = restaurantService.getPrimaryRestaurantOrDefault();
        LocalDate today = LocalDate.now(clock);
        List<DiningTable> activeTables = diningTableService.getActiveTables();

        model.addAttribute("reservationRequest", form);
        model.addAttribute("tables", activeTables);
        model.addAttribute("timeSlots", restaurantService.getAvailableStartSlots(restaurant));
        model.addAttribute("minDate", today);
        model.addAttribute("maxDate", today.plusDays(restaurant.getMaxAdvanceDays()));
        if (form.getDiningTableId() != null) {
            activeTables.stream()
                    .filter(t -> t.getId().equals(form.getDiningTableId()))
                    .findFirst()
                    .ifPresent(t -> model.addAttribute("selectedTable", t));
        }
    }
}
