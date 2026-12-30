package com.restaurant.booking.diningtable;

import com.restaurant.booking.diningtable.internal.DiningTableRepository;
import com.restaurant.booking.restaurant.Restaurant;
import com.restaurant.booking.restaurant.RestaurantService;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import com.restaurant.booking.shared.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
public class DiningTableService {

    private static final Logger log = LoggerFactory.getLogger(DiningTableService.class);

    private final DiningTableRepository diningTableRepository;
    private final Optional<TableReservationLookup> tableReservationLookup;
    private final RestaurantService restaurantService;
    private final Clock clock;

    public DiningTableService(
            DiningTableRepository diningTableRepository,
            Optional<TableReservationLookup> tableReservationLookup,
            RestaurantService restaurantService,
            Clock clock) {
        this.diningTableRepository = diningTableRepository;
        this.tableReservationLookup = tableReservationLookup;
        this.restaurantService = restaurantService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<DiningTable> getActiveTables() {
        return diningTableRepository.findByActiveTrueOrderByZoneAscTableCodeAsc();
    }

    @Transactional(readOnly = true)
    public List<DiningTable> getAllTablesForAdmin() {
        return diningTableRepository.findAllByOrderByZoneAscTableCodeAsc();
    }

    @Transactional(readOnly = true)
    public DiningTable getTableById(Long id) {
        return diningTableRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bàn ăn yêu cầu."));
    }

    @Transactional
    public DiningTable lockTableById(Long id) {
        return diningTableRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bàn ăn đã chọn."));
    }

    @Transactional(readOnly = true)
    public long countAllTables() {
        return diningTableRepository.count();
    }

    @Transactional(readOnly = true)
    public long countActiveTables() {
        return diningTableRepository.countByActiveTrue();
    }

    @Transactional(readOnly = true)
    public List<TableAvailabilityView> searchAvailableTables(
            LocalDate date, LocalTime startTime, Integer guestCount, SeatingZone zone) {
        Restaurant restaurant = restaurantService.getPrimaryRestaurant();
        int requestedGuests = (guestCount != null && guestCount > 0) ? guestCount : 1;

        List<DiningTable> activeTables = diningTableRepository.findByActiveTrueOrderByZoneAscTableCodeAsc();
        Set<Long> bookedIds = Set.of();

        if (date != null && startTime != null && tableReservationLookup.isPresent()) {
            LocalTime endTime = startTime.plusMinutes(restaurant.getReservationDurationMinutes());
            if (endTime.isAfter(startTime)) {
                bookedIds = tableReservationLookup.get().findBookedTableIdsForSlot(date, startTime, endTime);
            }
        }

        final Set<Long> occupiedTableIds = bookedIds;
        return activeTables.stream()
                .filter(table -> zone == null || table.getZone() == zone)
                .filter(table -> table.getCapacity() >= requestedGuests)
                .filter(table -> !occupiedTableIds.contains(table.getId()))
                .map(table -> new TableAvailabilityView(table, true))
                .toList();
    }

    @Transactional
    public DiningTable createTable(TableFormRequest request) {
        String normalizedCode = request.getTableCode().trim().toUpperCase(Locale.ROOT);
        if (diningTableRepository.existsByTableCodeIgnoreCase(normalizedCode)) {
            throw new BusinessRuleException("Mã bàn '" + normalizedCode + "' đã tồn tại.");
        }

        Restaurant restaurant = restaurantService.getPrimaryRestaurant();
        String resolvedImage = resolveImageUrl(request.getImageUrl(), request.getZone());

        DiningTable table = new DiningTable(
                normalizedCode,
                request.getName().trim(),
                request.getZone(),
                request.getCapacity(),
                request.getDescription().trim(),
                resolvedImage,
                restaurant
        );
        table.setActive(request.isActive());
        return diningTableRepository.save(table);
    }

    @Transactional
    public DiningTable updateTable(Long id, TableFormRequest request) {
        DiningTable table = diningTableRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bàn ăn yêu cầu."));
        String normalizedCode = request.getTableCode().trim().toUpperCase(Locale.ROOT);
        if (diningTableRepository.existsByTableCodeIgnoreCaseAndIdNot(normalizedCode, id)) {
            throw new BusinessRuleException("Mã bàn '" + normalizedCode + "' đã thuộc về bàn khác.");
        }

        LocalDate today = LocalDate.now(clock);
        if (!request.isActive() && hasUpcomingActiveReservation(id, today)) {
            throw new BusinessRuleException(
                    "Không thể tạm ngưng bàn '" + table.getName() + "' vì đang có đơn đặt bàn sắp tới chưa hoàn tất.");
        }

        Integer maxActiveGuests = findMaxActiveGuestCount(id, today);
        if (maxActiveGuests != null && request.getCapacity() < maxActiveGuests) {
            throw new BusinessRuleException(
                    "Không thể giảm sức chứa xuống " + request.getCapacity()
                            + " khách vì bàn đang có đơn đặt sắp tới cho " + maxActiveGuests + " khách.");
        }

        table.setTableCode(normalizedCode);
        table.setName(request.getName().trim());
        table.setZone(request.getZone());
        table.setCapacity(request.getCapacity());
        table.setDescription(request.getDescription().trim());
        table.setImageUrl(resolveImageUrl(request.getImageUrl(), request.getZone()));
        table.setActive(request.isActive());
        return diningTableRepository.save(table);
    }

    @Transactional
    public DiningTable toggleTableActive(Long id) {
        DiningTable table = diningTableRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bàn ăn yêu cầu."));
        if (table.isActive() && hasUpcomingActiveReservation(id, LocalDate.now(clock))) {
            throw new BusinessRuleException(
                    "Không thể tạm ngưng bàn '" + table.getName()
                            + "' vì đang có đơn đặt bàn sắp tới ở trạng thái hoạt động.");
        }
        table.setActive(!table.isActive());
        return diningTableRepository.save(table);
    }

    @Transactional
    public void seedDemoTablesIfNeeded(Restaurant restaurant) {
        if (diningTableRepository.count() == 0) {
            log.info("Seeding 8 demo dining tables across 4 seating zones.");
            diningTableRepository.saveAll(List.of(
                    new DiningTable("TABLE-01", "Bàn Cửa Sổ 01", SeatingZone.WINDOW_VIEW, 2,
                            "Bàn đôi đặt sát khung kính sáng thoáng, phù hợp buổi hẹn thân mật.",
                            SeatingZone.WINDOW_VIEW.getDefaultImageUrl(), restaurant),
                    new DiningTable("TABLE-02", "Bàn Cửa Sổ 02", SeatingZone.WINDOW_VIEW, 4,
                            "Bàn 4 khách đón ánh sáng tự nhiên với không gian thoáng nhẹ.",
                            SeatingZone.WINDOW_VIEW.getDefaultImageUrl(), restaurant),
                    new DiningTable("TABLE-03", "Bàn Sảnh Chính 01", SeatingZone.MAIN_HALL, 4,
                            "Vị trí trung tâm sảnh chính rộng rãi, thuận tiện phục vụ nhanh.",
                            SeatingZone.MAIN_HALL.getDefaultImageUrl(), restaurant),
                    new DiningTable("TABLE-04", "Bàn Sảnh Chính 02", SeatingZone.MAIN_HALL, 4,
                            "Không gian sáng sủa với ghế xanh dịu và bàn ăn hiện đại cho nhóm 4 khách.",
                            SeatingZone.MAIN_HALL.getDefaultImageUrl(), restaurant),
                    new DiningTable("TABLE-05", "Bàn Sảnh Gia Đình 03", SeatingZone.MAIN_HALL, 6,
                            "Bàn rộng 6 khách phù hợp bữa ăn gia đình hoặc nhóm bạn cuối tuần.",
                            SeatingZone.MAIN_HALL.getDefaultImageUrl(), restaurant),
                    new DiningTable("TABLE-06", "Bàn Sân Vườn 01", SeatingZone.GARDEN_TERRACE, 4,
                            "Khu sân vườn ngoài trời thoáng mát dưới giàn cây xanh.",
                            SeatingZone.GARDEN_TERRACE.getDefaultImageUrl(), restaurant),
                    new DiningTable("TABLE-07", "Bàn Sân Vườn 02", SeatingZone.GARDEN_TERRACE, 6,
                            "Bàn gỗ sân vườn sức chứa 6 khách, thích hợp dùng bữa chiều mát.",
                            SeatingZone.GARDEN_TERRACE.getDefaultImageUrl(), restaurant),
                    new DiningTable("TABLE-08", "Phòng Riêng VIP 01", SeatingZone.PRIVATE_VIP, 10,
                            "Phòng riêng cách âm trang nhã cho 8–10 khách, phù hợp tiếp đối tác và tiệc gia đình.",
                            SeatingZone.PRIVATE_VIP.getDefaultImageUrl(), restaurant)
            ));
            return;
        }
        migrateLegacyTablesIfNeeded();
    }

    private void migrateLegacyTablesIfNeeded() {
        List<DiningTable> tables = diningTableRepository.findAll();
        boolean changed = false;
        for (DiningTable table : tables) {
            String expectedImg = table.getZone().getDefaultImageUrl();
            if (table.getImageUrl() == null || table.getImageUrl().startsWith("/images/zone-")) {
                table.setImageUrl(expectedImg);
                changed = true;
            }
            if (table.getName() != null && (table.getName().contains("Lam Ngọc") || table.getName().contains("Thủy Tinh"))) {
                if ("W01".equals(table.getTableCode())) table.setName("Bàn Cửa Sổ 01");
                else if ("W02".equals(table.getTableCode())) table.setName("Bàn Cửa Sổ 02");
                else if ("V01".equals(table.getTableCode())) table.setName("Phòng Riêng VIP 01");
                else table.setName(table.getName().replace("Lam Ngọc", "").replace("Thủy Tinh", "").trim());
                changed = true;
            }
            if (table.getDescription() != null && table.getDescription().contains("hồ Tây")) {
                table.setDescription("Bàn 4 khách đón ánh sáng tự nhiên với không gian thoáng nhẹ.");
                changed = true;
            }
        }
        if (changed) {
            diningTableRepository.saveAll(tables);
            log.info("Migrated legacy dining table names/image paths cleanly.");
        }
    }

    private boolean hasUpcomingActiveReservation(Long tableId, LocalDate fromDate) {
        return tableReservationLookup
                .map(lookup -> lookup.existsUpcomingActiveForTable(tableId, fromDate))
                .orElse(false);
    }

    private Integer findMaxActiveGuestCount(Long tableId, LocalDate fromDate) {
        return tableReservationLookup
                .map(lookup -> lookup.findMaxActiveGuestCountForTable(tableId, fromDate))
                .orElse(null);
    }

    private String resolveImageUrl(String inputUrl, SeatingZone zone) {
        if (inputUrl == null || inputUrl.isBlank()) {
            return zone.getDefaultImageUrl();
        }
        String trimmed = inputUrl.trim();
        if (trimmed.contains("..") || !trimmed.startsWith("/images/")) {
            return zone.getDefaultImageUrl();
        }
        return trimmed;
    }
}
