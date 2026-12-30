package com.restaurant.booking.restaurant;

import com.restaurant.booking.restaurant.internal.RestaurantRepository;
import com.restaurant.booking.shared.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class RestaurantService {

    private static final Logger log = LoggerFactory.getLogger(RestaurantService.class);
    public static final int SLOT_STEP_MINUTES = 30;

    private final RestaurantRepository restaurantRepository;

    public RestaurantService(RestaurantRepository restaurantRepository) {
        this.restaurantRepository = restaurantRepository;
    }

    @Transactional(readOnly = true)
    public Restaurant getPrimaryRestaurant() {
        return restaurantRepository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new ResourceNotFoundException("Chưa cấu hình thông tin nhà hàng."));
    }

    @Transactional(readOnly = true)
    public Restaurant getPrimaryRestaurantOrDefault() {
        return restaurantRepository.findFirstByOrderByIdAsc()
                .orElseGet(RestaurantService::createDefaultProfile);
    }

    @Transactional
    public Restaurant ensurePrimaryRestaurantSeeded() {
        return restaurantRepository.findFirstByOrderByIdAsc()
                .map(this::migrateProfileIfNeeded)
                .orElseGet(() -> {
                    log.info("Seeding generic demo restaurant profile (TP. Hồ Chí Minh, Việt Nam)");
                    return restaurantRepository.save(createDefaultProfile());
                });
    }

    private Restaurant migrateProfileIfNeeded(Restaurant existing) {
        Restaurant canonical = createDefaultProfile();
        boolean needsUpdate = !canonical.getName().equals(existing.getName())
                || !canonical.getAddress().equals(existing.getAddress())
                || !canonical.getEmail().equals(existing.getEmail())
                || !canonical.getPhone().equals(existing.getPhone())
                || !canonical.getDescription().equals(existing.getDescription())
                || !canonical.getPolicySummary().equals(existing.getPolicySummary());
        if (needsUpdate) {
            log.info("Migrating existing restaurant profile to canonical generic demo details (TP. Hồ Chí Minh).");
            existing.setName(canonical.getName());
            existing.setTagline(canonical.getTagline());
            existing.setDescription(canonical.getDescription());
            existing.setAddress(canonical.getAddress());
            existing.setPhone(canonical.getPhone());
            existing.setEmail(canonical.getEmail());
            existing.setPolicySummary(canonical.getPolicySummary());
            return restaurantRepository.save(existing);
        }
        return existing;
    }

    public List<LocalTime> getAvailableStartSlots(Restaurant restaurant) {
        List<LocalTime> slots = new ArrayList<>();
        LocalTime cursor = restaurant.getOpeningTime();
        LocalTime lastStart = restaurant.getClosingTime().minusMinutes(restaurant.getReservationDurationMinutes());
        while (!cursor.isAfter(lastStart)) {
            slots.add(cursor);
            LocalTime next = cursor.plusMinutes(SLOT_STEP_MINUTES);
            if (!next.isAfter(cursor)) {
                break;
            }
            cursor = next;
        }
        return slots;
    }

    public static Restaurant createDefaultProfile() {
        return new Restaurant(
                "Hệ thống đặt bàn nhà hàng",
                "Đặt bàn trực tuyến và chọn món trước cho bữa ăn trọn vẹn (Dữ liệu minh họa)",
                "Hệ thống đặt bàn nhà hàng cho phép khách hàng kiểm tra bàn trống theo khung giờ, đặt chỗ trực tuyến, "
                        + "khám phá thực đơn và gửi đơn món gắn với lịch đặt bàn. Toàn bộ địa điểm, liên hệ và bảng giá là dữ liệu minh họa.",
                "TP. Hồ Chí Minh, Việt Nam",
                "0000 000 000",
                "contact@example.com",
                LocalTime.of(10, 0),
                LocalTime.of(22, 0),
                90,
                60,
                30,
                "Mỗi lượt đặt bàn giữ chỗ cố định 90 phút trên 1 bàn vật lý. Đơn đặt bàn trực tuyến cho bàn trống được xác nhận tự động. "
                        + "Quý khách có thể hủy miễn phí trước giờ hẹn tối thiểu 60 phút nếu chưa có đơn món đang chế biến, đã phục vụ hoặc đã thanh toán. Hỗ trợ thanh toán tại nhà hàng hoặc qua cổng VNPay Sandbox (dữ liệu minh họa)."
        );
    }
}
