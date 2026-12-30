package com.restaurant.booking.admin.internal;

import com.restaurant.booking.admin.AdminDashboardStats;
import com.restaurant.booking.diningtable.DiningTable;
import com.restaurant.booking.diningtable.DiningTableService;
import com.restaurant.booking.diningtable.SeatingZone;
import com.restaurant.booking.diningtable.TableFormRequest;
import com.restaurant.booking.menu.MenuCategory;
import com.restaurant.booking.menu.MenuCategoryForm;
import com.restaurant.booking.menu.MenuItem;
import com.restaurant.booking.menu.MenuItemForm;
import com.restaurant.booking.menu.MenuService;
import com.restaurant.booking.messaging.OutboxService;
import com.restaurant.booking.order.FoodOrder;
import com.restaurant.booking.order.FoodOrderService;
import com.restaurant.booking.order.FoodOrderStatus;
import com.restaurant.booking.payment.PaymentMethod;
import com.restaurant.booking.payment.PaymentService;
import com.restaurant.booking.payment.PaymentStatus;
import com.restaurant.booking.reservation.Reservation;
import com.restaurant.booking.reservation.ReservationService;
import com.restaurant.booking.reservation.ReservationStatus;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import com.restaurant.booking.shared.exception.ReservationConflictException;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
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
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final DiningTableService diningTableService;
    private final ReservationService reservationService;
    private final MenuService menuService;
    private final FoodOrderService foodOrderService;
    private final PaymentService paymentService;
    private final OutboxService outboxService;
    private final Clock clock;

    public AdminController(
            DiningTableService diningTableService,
            ReservationService reservationService,
            MenuService menuService,
            FoodOrderService foodOrderService,
            PaymentService paymentService,
            OutboxService outboxService,
            Clock clock) {
        this.diningTableService = diningTableService;
        this.reservationService = reservationService;
        this.menuService = menuService;
        this.foodOrderService = foodOrderService;
        this.paymentService = paymentService;
        this.outboxService = outboxService;
        this.clock = clock;
    }

    @GetMapping
    public String dashboard(Model model) {
        LocalDate today = LocalDate.now(clock);
        Map<ReservationStatus, Long> reservationCounts = reservationService.countAllByStatus();
        Map<FoodOrderStatus, Long> orderCounts = foodOrderService.countAllByStatus();
        Map<PaymentStatus, Long> paymentCounts = paymentService.countAllByStatus();

        long totalReservations = reservationCounts.values().stream().mapToLong(Long::longValue).sum();
        AdminDashboardStats stats = new AdminDashboardStats(
                totalReservations,
                reservationService.countByDate(today),
                diningTableService.countAllTables(),
                diningTableService.countActiveTables(),
                reservationCounts.getOrDefault(ReservationStatus.PENDING, 0L),
                reservationCounts.getOrDefault(ReservationStatus.CONFIRMED, 0L),
                reservationCounts.getOrDefault(ReservationStatus.COMPLETED, 0L),
                reservationCounts.getOrDefault(ReservationStatus.CANCELLED, 0L),
                menuService.countAllItems(),
                menuService.countAvailableItems(),
                orderCounts.getOrDefault(FoodOrderStatus.PENDING, 0L),
                orderCounts.getOrDefault(FoodOrderStatus.PREPARING, 0L),
                orderCounts.getOrDefault(FoodOrderStatus.SERVED, 0L),
                outboxService.countPending(),
                paymentCounts.getOrDefault(PaymentStatus.PAID, 0L),
                paymentCounts.getOrDefault(PaymentStatus.PENDING, 0L)
        );

        List<Reservation> recentReservations = reservationService.getRecentReservations(6);
        List<FoodOrder> recentOrders = foodOrderService.getRecentOrders(6);

        model.addAttribute("stats", stats);
        model.addAttribute("recentReservations", recentReservations);
        model.addAttribute("recentOrders", recentOrders);
        return "admin/dashboard";
    }

    // ==================== RESERVATIONS ====================

    @GetMapping("/reservations")
    public String manageReservations(
            @RequestParam(required = false) ReservationStatus status,
            @RequestParam(required = false) String q,
            Model model) {
        model.addAttribute("reservations", reservationService.getAllReservationsForAdmin(status, q));
        model.addAttribute("selectedStatus", status);
        model.addAttribute("keyword", q != null ? q.trim() : "");
        model.addAttribute("statuses", ReservationStatus.values());
        return "admin/reservations";
    }

    @PostMapping("/reservations/{id}/confirm")
    public String confirmReservation(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            Reservation confirmed = reservationService.confirmReservationByAdmin(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã xác nhận đơn #" + confirmed.getReservationCode()
                            + " và phát sự kiện thông báo qua RabbitMQ.");
        } catch (BusinessRuleException | ReservationConflictException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/reservations";
    }

    @PostMapping("/reservations/{id}/complete")
    public String completeReservation(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            Reservation completed = reservationService.completeReservationByAdmin(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã đánh dấu hoàn thành đơn #" + completed.getReservationCode() + ".");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/reservations";
    }

    @PostMapping("/reservations/{id}/cancel")
    public String cancelReservation(
            @PathVariable Long id,
            @RequestParam(required = false) String reason,
            RedirectAttributes redirectAttributes) {
        try {
            Reservation cancelled = reservationService.cancelReservationByAdmin(id, reason);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã hủy/từ chối đơn #" + cancelled.getReservationCode() + ".");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/reservations";
    }

    // ==================== TABLES ====================

    @GetMapping("/tables")
    public String manageTables(Model model) {
        model.addAttribute("tables", diningTableService.getAllTablesForAdmin());
        return "admin/tables";
    }

    @GetMapping("/tables/new")
    public String newTableForm(Model model) {
        model.addAttribute("tableForm", new TableFormRequest());
        model.addAttribute("zones", SeatingZone.values());
        model.addAttribute("isEdit", false);
        return "admin/table-form";
    }

    @PostMapping("/tables")
    public String createTable(
            @Valid @ModelAttribute("tableForm") TableFormRequest request,
            BindingResult bindingResult,
            HttpServletResponse response,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("zones", SeatingZone.values());
            model.addAttribute("isEdit", false);
            return "admin/table-form";
        }
        try {
            DiningTable saved = diningTableService.createTable(request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã thêm bàn mới: " + saved.getName() + " (" + saved.getTableCode() + ").");
            return "redirect:/admin/tables";
        } catch (BusinessRuleException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("zones", SeatingZone.values());
            model.addAttribute("isEdit", false);
            return "admin/table-form";
        }
    }

    @GetMapping("/tables/{id}/edit")
    public String editTableForm(@PathVariable Long id, Model model) {
        DiningTable table = diningTableService.getTableById(id);
        model.addAttribute("tableId", id);
        model.addAttribute("tableForm", TableFormRequest.fromEntity(table));
        model.addAttribute("zones", SeatingZone.values());
        model.addAttribute("isEdit", true);
        return "admin/table-form";
    }

    @PostMapping("/tables/{id}")
    public String updateTable(
            @PathVariable Long id,
            @Valid @ModelAttribute("tableForm") TableFormRequest request,
            BindingResult bindingResult,
            HttpServletResponse response,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("tableId", id);
            model.addAttribute("zones", SeatingZone.values());
            model.addAttribute("isEdit", true);
            return "admin/table-form";
        }
        try {
            DiningTable updated = diningTableService.updateTable(id, request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã cập nhật thông tin bàn " + updated.getName() + ".");
            return "redirect:/admin/tables";
        } catch (BusinessRuleException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("tableId", id);
            model.addAttribute("zones", SeatingZone.values());
            model.addAttribute("isEdit", true);
            return "admin/table-form";
        }
    }

    @PostMapping("/tables/{id}/toggle")
    public String toggleTable(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            DiningTable table = diningTableService.toggleTableActive(id);
            String statusText = table.isActive() ? "đang mở phục vụ" : "tạm ngưng phục vụ";
            redirectAttributes.addFlashAttribute("successMessage",
                    "Bàn " + table.getName() + " đã chuyển sang trạng thái " + statusText + ".");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/tables";
    }

    // ==================== MENU MANAGEMENT ====================

    @GetMapping("/menu")
    public String manageMenu(Model model) {
        model.addAttribute("categories", menuService.getAllCategoriesForAdmin());
        model.addAttribute("items", menuService.getAllItemsForAdmin());
        return "admin/menu";
    }

    @GetMapping("/menu/categories/new")
    public String newCategoryForm(Model model) {
        model.addAttribute("categoryForm", new MenuCategoryForm());
        model.addAttribute("isEdit", false);
        return "admin/menu-category-form";
    }

    @PostMapping("/menu/categories")
    public String createCategory(
            @Valid @ModelAttribute("categoryForm") MenuCategoryForm form,
            BindingResult bindingResult,
            HttpServletResponse response,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("isEdit", false);
            return "admin/menu-category-form";
        }
        try {
            MenuCategory saved = menuService.createCategory(form);
            redirectAttributes.addFlashAttribute("successMessage", "Đã thêm danh mục '" + saved.getName() + "'.");
            return "redirect:/admin/menu";
        } catch (BusinessRuleException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("isEdit", false);
            return "admin/menu-category-form";
        }
    }

    @GetMapping("/menu/categories/{id}/edit")
    public String editCategoryForm(@PathVariable Long id, Model model) {
        MenuCategory category = menuService.getCategoryById(id);
        model.addAttribute("categoryId", id);
        model.addAttribute("categoryForm", MenuCategoryForm.fromEntity(category));
        model.addAttribute("isEdit", true);
        return "admin/menu-category-form";
    }

    @PostMapping("/menu/categories/{id}")
    public String updateCategory(
            @PathVariable Long id,
            @Valid @ModelAttribute("categoryForm") MenuCategoryForm form,
            BindingResult bindingResult,
            HttpServletResponse response,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("categoryId", id);
            model.addAttribute("isEdit", true);
            return "admin/menu-category-form";
        }
        try {
            MenuCategory updated = menuService.updateCategory(id, form);
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật danh mục '" + updated.getName() + "'.");
            return "redirect:/admin/menu";
        } catch (BusinessRuleException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("categoryId", id);
            model.addAttribute("isEdit", true);
            return "admin/menu-category-form";
        }
    }

    @PostMapping("/menu/categories/{id}/toggle")
    public String toggleCategory(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        MenuCategory updated = menuService.toggleCategoryActive(id);
        redirectAttributes.addFlashAttribute("successMessage",
                "Danh mục '" + updated.getName() + "' đã chuyển sang trạng thái "
                        + (updated.isActive() ? "đang hoạt động." : "tạm ẩn."));
        return "redirect:/admin/menu";
    }

    @GetMapping("/menu/items/new")
    public String newMenuItemForm(Model model) {
        model.addAttribute("itemForm", new MenuItemForm());
        model.addAttribute("categories", menuService.getAllCategoriesForAdmin());
        model.addAttribute("localImages", menuService.getAllowedLocalMenuImages());
        model.addAttribute("isEdit", false);
        return "admin/menu-item-form";
    }

    @PostMapping("/menu/items")
    public String createMenuItem(
            @Valid @ModelAttribute("itemForm") MenuItemForm form,
            BindingResult bindingResult,
            HttpServletResponse response,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("categories", menuService.getAllCategoriesForAdmin());
            model.addAttribute("localImages", menuService.getAllowedLocalMenuImages());
            model.addAttribute("isEdit", false);
            return "admin/menu-item-form";
        }
        try {
            MenuItem saved = menuService.createItem(form);
            redirectAttributes.addFlashAttribute("successMessage", "Đã thêm món '" + saved.getName() + "' vào thực đơn.");
            return "redirect:/admin/menu";
        } catch (BusinessRuleException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("categories", menuService.getAllCategoriesForAdmin());
            model.addAttribute("localImages", menuService.getAllowedLocalMenuImages());
            model.addAttribute("isEdit", false);
            return "admin/menu-item-form";
        }
    }

    @GetMapping("/menu/items/{id}/edit")
    public String editMenuItemForm(@PathVariable Long id, Model model) {
        MenuItem item = menuService.getItemDetail(id);
        model.addAttribute("itemId", id);
        model.addAttribute("itemForm", MenuItemForm.fromEntity(item));
        model.addAttribute("categories", menuService.getAllCategoriesForAdmin());
        model.addAttribute("localImages", menuService.getAllowedLocalMenuImages());
        model.addAttribute("isEdit", true);
        return "admin/menu-item-form";
    }

    @PostMapping("/menu/items/{id}")
    public String updateMenuItem(
            @PathVariable Long id,
            @Valid @ModelAttribute("itemForm") MenuItemForm form,
            BindingResult bindingResult,
            HttpServletResponse response,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("itemId", id);
            model.addAttribute("categories", menuService.getAllCategoriesForAdmin());
            model.addAttribute("localImages", menuService.getAllowedLocalMenuImages());
            model.addAttribute("isEdit", true);
            return "admin/menu-item-form";
        }
        try {
            MenuItem updated = menuService.updateItem(id, form);
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật món '" + updated.getName() + "'.");
            return "redirect:/admin/menu";
        } catch (BusinessRuleException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("itemId", id);
            model.addAttribute("categories", menuService.getAllCategoriesForAdmin());
            model.addAttribute("localImages", menuService.getAllowedLocalMenuImages());
            model.addAttribute("isEdit", true);
            return "admin/menu-item-form";
        }
    }

    @PostMapping("/menu/items/{id}/toggle-available")
    public String toggleMenuItemAvailability(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        MenuItem updated = menuService.toggleItemAvailability(id);
        redirectAttributes.addFlashAttribute("successMessage",
                "Món '" + updated.getName() + "' đã chuyển sang trạng thái "
                        + (updated.isAvailable() ? "đang phục vụ." : "tạm hết món."));
        return "redirect:/admin/menu";
    }

    @PostMapping("/menu/items/{id}/toggle-featured")
    public String toggleMenuItemFeatured(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        MenuItem updated = menuService.toggleItemFeatured(id);
        redirectAttributes.addFlashAttribute("successMessage",
                "Món '" + updated.getName() + "' đã "
                        + (updated.isFeatured() ? "được đánh dấu nổi bật." : "bỏ đánh dấu nổi bật."));
        return "redirect:/admin/menu";
    }

    // ==================== FOOD ORDERS ====================

    @GetMapping("/orders")
    public String manageOrders(
            @RequestParam(required = false) FoodOrderStatus status,
            @RequestParam(required = false) String q,
            Model model) {
        model.addAttribute("orders", foodOrderService.getAllOrdersForAdmin(status, q));
        model.addAttribute("selectedStatus", status);
        model.addAttribute("keyword", q != null ? q.trim() : "");
        model.addAttribute("statuses", FoodOrderStatus.values());
        return "admin/orders";
    }

    @PostMapping("/orders/{id}/status")
    public String updateOrderStatus(
            @PathVariable Long id,
            @RequestParam FoodOrderStatus targetStatus,
            RedirectAttributes redirectAttributes) {
        try {
            FoodOrder updated = foodOrderService.updateStatusByAdmin(id, targetStatus);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đơn món #" + updated.getOrderCode() + " đã chuyển sang trạng thái '"
                            + updated.getStatus().getDisplayName() + "'.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/orders";
    }

    // ==================== PAYMENTS ====================

    @GetMapping("/payments")
    public String managePayments(
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) PaymentMethod method,
            @RequestParam(required = false) String q,
            Model model) {
        model.addAttribute("payments", paymentService.getAllPaymentsForAdmin(status, method, q));
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedMethod", method);
        model.addAttribute("keyword", q != null ? q.trim() : "");
        model.addAttribute("statuses", PaymentStatus.values());
        model.addAttribute("methods", PaymentMethod.values());
        model.addAttribute("vnpayConfigured", paymentService.isVnpaySandboxConfigured());
        return "admin/payments";
    }
}
