package com.restaurant.booking.shared.web;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ErrorPageController {

    @GetMapping("/error/400")
    public String badRequest(HttpServletResponse response, Model model) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        model.addAttribute("errorTitle", "Yêu cầu không hợp lệ");
        model.addAttribute("errorMessage", "Dữ liệu hoặc tham số yêu cầu không hợp lệ.");
        return "error/400";
    }

    @GetMapping("/error/403")
    public String forbidden(HttpServletResponse response, Model model) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        model.addAttribute("errorTitle", "Truy cập bị từ chối");
        model.addAttribute("errorMessage", "Tài khoản của bạn không có quyền truy cập khu vực này.");
        return "error/403";
    }

    @GetMapping("/error/404")
    public String notFound(HttpServletResponse response, Model model) {
        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        model.addAttribute("errorTitle", "Trang không tồn tại");
        model.addAttribute("errorMessage", "Đường dẫn bạn yêu cầu không tồn tại hoặc đã được chuyển đi.");
        return "error/404";
    }

    @GetMapping("/error/409")
    public String conflict(HttpServletResponse response, Model model) {
        response.setStatus(HttpServletResponse.SC_CONFLICT);
        model.addAttribute("errorTitle", "Xung đột dữ liệu");
        model.addAttribute("errorMessage", "Yêu cầu xung đột với trạng thái hiện tại. Vui lòng kiểm tra và thử lại.");
        return "error/409";
    }
}
