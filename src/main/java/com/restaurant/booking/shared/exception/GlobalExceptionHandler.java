package com.restaurant.booking.shared.exception;

import com.restaurant.booking.shared.web.GlobalModelContributor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final List<GlobalModelContributor> contributors;

    public GlobalExceptionHandler(List<GlobalModelContributor> contributors) {
        this.contributors = contributors;
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class, IllegalArgumentException.class})
    public String handleBadRequest(
            Exception ex,
            HttpServletRequest request,
            HttpServletResponse response,
            Model model) {
        populateLayoutDefaults(request, model);
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        model.addAttribute("errorTitle", "Yêu cầu không hợp lệ");
        model.addAttribute("errorMessage", "Tham số gửi lên không hợp lệ. Vui lòng kiểm tra lại dữ liệu.");
        return "error/400";
    }

    @ExceptionHandler(ReservationConflictException.class)
    public String handleConflict(
            ReservationConflictException ex,
            HttpServletRequest request,
            HttpServletResponse response,
            Model model) {
        populateLayoutDefaults(request, model);
        response.setStatus(HttpServletResponse.SC_CONFLICT);
        model.addAttribute("errorTitle", "Xung đột dữ liệu đặt bàn");
        model.addAttribute("errorMessage", ex.getMessage());
        return "error/409";
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public String handleNotFound(
            ResourceNotFoundException ex,
            HttpServletRequest request,
            HttpServletResponse response,
            Model model) {
        populateLayoutDefaults(request, model);
        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        model.addAttribute("errorTitle", "Không tìm thấy nội dung");
        model.addAttribute("errorMessage", ex.getMessage());
        return "error/404";
    }

    @ExceptionHandler(AccessDeniedException.class)
    public String handleAccessDenied(
            AccessDeniedException ex,
            HttpServletRequest request,
            HttpServletResponse response,
            Model model) {
        populateLayoutDefaults(request, model);
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        model.addAttribute("errorTitle", "Không có quyền truy cập");
        model.addAttribute("errorMessage",
                ex.getMessage() != null ? ex.getMessage() : "Bạn không có quyền thực hiện thao tác này.");
        return "error/403";
    }

    @ExceptionHandler(Exception.class)
    public String handleUnexpected(
            Exception ex,
            HttpServletRequest request,
            HttpServletResponse response,
            Model model) {
        log.error("Unhandled application error", ex);
        populateLayoutDefaults(request, model);
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        model.addAttribute("errorTitle", "Đã xảy ra lỗi hệ thống");
        model.addAttribute("errorMessage", "Hệ thống đang gặp sự cố tạm thời. Vui lòng thử lại sau ít phút.");
        return "error/500";
    }

    private void populateLayoutDefaults(HttpServletRequest request, Model model) {
        model.addAttribute("currentPath", request != null ? request.getRequestURI() : "/");
        model.addAttribute("unreadNotificationCount", 0L);
        model.addAttribute("cartItemCount", 0);
        for (GlobalModelContributor contributor : contributors) {
            try {
                contributor.contributeErrorDefaults(model);
            } catch (RuntimeException ignored) {
                // Keep error page rendering resilient even if DB is temporarily unavailable
            }
        }
    }
}
