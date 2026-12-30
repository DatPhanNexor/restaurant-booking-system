package com.restaurant.booking.menu;

import com.restaurant.booking.menu.internal.MenuCategoryRepository;
import com.restaurant.booking.menu.internal.MenuItemRepository;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import com.restaurant.booking.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MenuService {

    public static final String DEFAULT_FOOD_IMAGE = "/images/placeholders/food-placeholder.svg";

    private static final List<String> ALLOWED_MENU_IMAGES = List.of(
            "/images/menu/goi-cuon-tom.jpg",
            "/images/menu/cha-gio-hai-san.jpg",
            "/images/menu/goi-ngo-sen.jpg",
            "/images/menu/sup-cua.jpg",
            "/images/menu/salad-rau-cu.jpg",
            "/images/menu/bo-nuong-sot-tieu.jpg",
            "/images/menu/ga-nuong-mat-ong.jpg",
            "/images/menu/suon-nuong-bbq.jpg",
            "/images/menu/ca-hoi-ap-chao.jpg",
            "/images/menu/vit-quay.jpg",
            "/images/menu/tom-nuong-muoi-ot.jpg",
            "/images/menu/muc-nuong-sa-te.jpg",
            "/images/menu/ngheu-hap-sa.jpg",
            "/images/menu/ca-chem-hap.jpg",
            "/images/menu/cua-rang-me.jpg",
            "/images/menu/com-chien-hai-san.jpg",
            "/images/menu/com-chien-bo.jpg",
            "/images/menu/mi-xao-hai-san.jpg",
            "/images/menu/lau-hai-san.jpg",
            "/images/menu/lau-bo.jpg",
            "/images/menu/panna-cotta-xoai.jpg",
            "/images/menu/che-khuc-bach.jpg",
            "/images/menu/banh-flan.jpg",
            "/images/menu/kem-vani.jpg",
            "/images/menu/trai-cay-theo-mua.jpg",
            "/images/menu/nuoc-cam-tuoi.jpg",
            "/images/menu/tra-dao.jpg",
            "/images/menu/nuoc-chanh.jpg",
            "/images/menu/sinh-to-xoai.jpg",
            "/images/menu/nuoc-suoi.jpg",
            DEFAULT_FOOD_IMAGE
    );

    private final MenuCategoryRepository categoryRepository;
    private final MenuItemRepository itemRepository;

    public MenuService(MenuCategoryRepository categoryRepository, MenuItemRepository itemRepository) {
        this.categoryRepository = categoryRepository;
        this.itemRepository = itemRepository;
    }

    public List<String> getAllowedLocalMenuImages() {
        return ALLOWED_MENU_IMAGES;
    }

    @Transactional(readOnly = true)
    public List<MenuCategory> getActiveCategories() {
        return categoryRepository.findByActiveTrueOrderByDisplayOrderAscNameAsc();
    }

    @Transactional(readOnly = true)
    public List<MenuCategory> getAllCategoriesForAdmin() {
        return categoryRepository.findAllByOrderByDisplayOrderAscNameAsc();
    }

    @Transactional(readOnly = true)
    public MenuCategory getCategoryById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục món ăn."));
    }

    @Transactional(readOnly = true)
    public List<MenuItem> searchPublicMenu(Long categoryId, String keyword) {
        String cleanKeyword = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        return itemRepository.searchPublicMenu(categoryId, cleanKeyword);
    }

    @Transactional(readOnly = true)
    public List<MenuItem> getFeaturedItems() {
        return itemRepository.findFeaturedAvailable();
    }

    @Transactional(readOnly = true)
    public List<MenuItem> getAllItemsForAdmin() {
        return itemRepository.findAllWithCategory();
    }

    @Transactional(readOnly = true)
    public MenuItem getItemDetail(Long id) {
        return itemRepository.findDetailById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy món ăn yêu cầu."));
    }

    @Transactional(readOnly = true)
    public Optional<MenuItem> findItemDetailById(Long id) {
        return itemRepository.findDetailById(id);
    }

    @Transactional(readOnly = true)
    public Map<Long, MenuItem> findItemDetailsByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return itemRepository.findDetailsByIdIn(ids).stream()
                .collect(Collectors.toMap(MenuItem::getId, Function.identity()));
    }

    @Transactional(readOnly = true)
    public long countAllItems() {
        return itemRepository.count();
    }

    @Transactional(readOnly = true)
    public long countAvailableItems() {
        return itemRepository.countByAvailableTrue();
    }

    @Transactional
    public MenuCategory createCategory(MenuCategoryForm form) {
        String name = form.getName().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessRuleException("Danh mục '" + name + "' đã tồn tại.");
        }
        return categoryRepository.save(new MenuCategory(
                name, form.getDescription().trim(), form.getDisplayOrder(), form.isActive()));
    }

    @Transactional
    public MenuCategory updateCategory(Long id, MenuCategoryForm form) {
        MenuCategory category = getCategoryById(id);
        String name = form.getName().trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new BusinessRuleException("Danh mục '" + name + "' đã thuộc về mục khác.");
        }
        category.setName(name);
        category.setDescription(form.getDescription().trim());
        category.setDisplayOrder(form.getDisplayOrder());
        category.setActive(form.isActive());
        return categoryRepository.save(category);
    }

    @Transactional
    public MenuCategory toggleCategoryActive(Long id) {
        MenuCategory category = getCategoryById(id);
        category.setActive(!category.isActive());
        return categoryRepository.save(category);
    }

    @Transactional
    public MenuItem createItem(MenuItemForm form) {
        String name = form.getName().trim();
        if (itemRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessRuleException("Món ăn '" + name + "' đã tồn tại trong thực đơn.");
        }
        MenuCategory category = getCategoryById(form.getCategoryId());
        BigDecimal normalizedPrice = validateAndNormalizePrice(form.getPrice());
        String safeImage = sanitizeImagePath(form.getImagePath());

        return itemRepository.save(new MenuItem(
                category,
                name,
                form.getDescription().trim(),
                normalizedPrice,
                safeImage,
                form.isAvailable(),
                form.isFeatured()
        ));
    }

    @Transactional
    public MenuItem updateItem(Long id, MenuItemForm form) {
        MenuItem item = getItemDetail(id);
        String name = form.getName().trim();
        if (itemRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new BusinessRuleException("Món ăn '" + name + "' đã tồn tại.");
        }
        MenuCategory category = getCategoryById(form.getCategoryId());
        BigDecimal normalizedPrice = validateAndNormalizePrice(form.getPrice());
        String safeImage = sanitizeImagePath(form.getImagePath());

        item.setCategory(category);
        item.setName(name);
        item.setDescription(form.getDescription().trim());
        item.setPrice(normalizedPrice);
        item.setImagePath(safeImage);
        item.setAvailable(form.isAvailable());
        item.setFeatured(form.isFeatured());
        return itemRepository.save(item);
    }

    @Transactional
    public MenuItem toggleItemAvailability(Long id) {
        MenuItem item = getItemDetail(id);
        item.setAvailable(!item.isAvailable());
        return itemRepository.save(item);
    }

    @Transactional
    public MenuItem toggleItemFeatured(Long id) {
        MenuItem item = getItemDetail(id);
        item.setFeatured(!item.isFeatured());
        return itemRepository.save(item);
    }

    @Transactional
    public void seedDemoMenuCatalogIdempotently() {
        MenuCategory catAppetizer = upsertCategory(
                "Khai vị", "Appetizers",
                "Các món khai vị nhẹ nhàng, thanh mát mở đầu bữa ăn.",
                "Light, refreshing Vietnamese starters to open your meal.", 1);
        MenuCategory catMain = upsertCategory(
                "Món chính", "Main Courses",
                "Các món thịt, gia cầm và cá chế biến đậm đà phục vụ bữa chính.",
                "Savory grilled, roasted, and pan-seared mains crafted for dinner and lunch.", 2);
        MenuCategory catSeafood = upsertCategory(
                "Hải sản", "Seafood",
                "Hải sản tươi chế biến nướng, hấp và rang sốt đặc trưng.",
                "Fresh coastal seafood grilled, steamed, or wok-tossed in house sauces.", 3);
        MenuCategory catRiceNoodleHotpot = upsertCategory(
                "Cơm, mì và lẩu", "Rice, Noodles & Hotpot",
                "Các món cơm chiên, mì xào và lẩu nóng dùng chung cho nhóm.",
                "Wok-fried rice, stir-fried noodles, and hearty sharing hotpots.", 4);
        MenuCategory catDessert = upsertCategory(
                "Tráng miệng", "Desserts",
                "Món ngọt mát lạnh và trái cây tươi kết thúc bữa ăn.",
                "Chilled sweet finishes and seasonal fresh fruit platters.", 5);
        MenuCategory catDrinks = upsertCategory(
                "Đồ uống", "Beverages",
                "Nước ép, trà trái cây, sinh tố và nước giải khát.",
                "Fresh juices, iced fruit teas, smoothies, and chilled mineral water.", 6);

        seedDishIfMissing(catAppetizer, "Gỏi cuốn tôm", "Fresh Shrimp Spring Rolls",
                "Gỏi cuốn tươi với tôm luộc, rau sống, bún tươi và nước chấm tương đậu phộng.",
                "Chilled rice paper rolls filled with poached shrimp, herbs, rice vermicelli, and peanut dip.",
                "65000.00", "/images/menu/goi-cuon-tom.jpg", true);
        seedDishIfMissing(catAppetizer, "Chả giò hải sản", "Crispy Seafood Spring Rolls",
                "Chả giò chiên giòn nhân tôm, thịt cua và miến dong ăn kèm nước mắm chua ngọt.",
                "Golden fried spring rolls stuffed with shrimp, crab meat, and glass noodles with tangy fish sauce.",
                "75000.00", "/images/menu/cha-gio-hai-san.jpg", false);
        seedDishIfMissing(catAppetizer, "Gỏi ngó sen", "Lotus Stem Salad",
                "Ngó sen giòn trộn tôm thịt, rau răm, đậu phộng rang và nước trộn chua ngọt thanh mát.",
                "Crunchy lotus stems tossed with shrimp, pork, Vietnamese coriander, roasted peanuts, and citrus dressing.",
                "85000.00", "/images/menu/goi-ngo-sen.jpg", false);
        seedDishIfMissing(catAppetizer, "Súp cua", "Crab & Corn Soup",
                "Súp cua nóng sánh mịn với thịt cua, trứng cút, nấm đông cô và rau mùi.",
                "Silky hot crab soup with sweet corn, quail eggs, shiitake mushrooms, and fresh cilantro.",
                "68000.00", "/images/menu/sup-cua.jpg", false);
        seedDishIfMissing(catAppetizer, "Salad rau củ", "Garden Vegetable Salad",
                "Rau xà lách tươi, cà chua bi, dưa leo và sốt mè rang thanh nhẹ.",
                "Crisp lettuce, cherry tomatoes, cucumber, and light roasted sesame dressing.",
                "58000.00", "/images/menu/salad-rau-cu.jpg", false);

        seedDishIfMissing(catMain, "Bò nướng sốt tiêu", "Grilled Beef with Black Pepper Sauce",
                "Thịt bò áp chảo mềm ngọt phủ sốt tiêu đen thơm nồng, dùng kèm rau củ nướng.",
                "Tender seared beef topped with aromatic black pepper sauce and roasted vegetables.",
                "195000.00", "/images/menu/bo-nuong-sot-tieu.jpg", true);
        seedDishIfMissing(catMain, "Gà nướng mật ong", "Honey Glazed Roast Chicken",
                "Gà ta ướp mật ong và thảo mộc nướng vàng giòn da, thịt mềm thơm.",
                "Free-range chicken marinated in honey and herbs, roasted until golden and succulent.",
                "165000.00", "/images/menu/ga-nuong-mat-ong.jpg", false);
        seedDishIfMissing(catMain, "Sườn nướng BBQ", "BBQ Grilled Pork Ribs",
                "Sườn heo nướng chậm thấm sốt BBQ đậm vị, dùng kèm khoai tây và salad.",
                "Slow-roasted pork ribs glazed in smoky house BBQ sauce with potatoes and side salad.",
                "185000.00", "/images/menu/suon-nuong-bbq.jpg", true);
        seedDishIfMissing(catMain, "Cá hồi áp chảo", "Pan-Seared Salmon Fillet",
                "Phi lê cá hồi áp chảo giòn da, ăn kèm măng tây và sốt bơ chanh dịu nhẹ.",
                "Crispy-skin salmon fillet served with sautéed asparagus and bright lemon butter sauce.",
                "215000.00", "/images/menu/ca-hoi-ap-chao.jpg", true);
        seedDishIfMissing(catMain, "Vịt quay", "Roasted Duck",
                "Vịt quay da giòn màu hổ phách chặt miếng vừa ăn kèm nước chấm truyền thống.",
                "Crisp amber-skinned roasted duck carved into slices with traditional savory dipping sauce.",
                "190000.00", "/images/menu/vit-quay.jpg", false);

        seedDishIfMissing(catSeafood, "Tôm nướng muối ớt", "Chili-Salt Grilled Prawns",
                "Tôm sú tươi tẩm muối ớt nướng than hồng thơm lừng, thịt chắc ngọt.",
                "Charcoal-grilled tiger prawns seasoned with sea salt and crushed red chili.",
                "175000.00", "/images/menu/tom-nuong-muoi-ot.jpg", true);
        seedDishIfMissing(catSeafood, "Mực nướng sa tế", "Satay Grilled Squid",
                "Mực ống tươi ướp sa tế cay nhẹ nướng chín tới giữ độ giòn tự nhiên.",
                "Fresh squid marinated in mild lemongrass chili satay and flame-grilled for tender crunch.",
                "168000.00", "/images/menu/muc-nuong-sa-te.jpg", false);
        seedDishIfMissing(catSeafood, "Nghêu hấp sả", "Steamed Clams with Lemongrass",
                "Nghêu tươi hấp sả ớt và lá chanh, nước dùng ngọt thanh thơm dịu.",
                "Fresh clams steamed with bruised lemongrass, chili, and fragrant lime leaves.",
                "95000.00", "/images/menu/ngheu-hap-sa.jpg", false);
        seedDishIfMissing(catSeafood, "Cá chẽm hấp", "Steamed Sea Bass with Ginger & Soy",
                "Cá chẽm tươi hấp gừng hành và nước tương đậm vị, giữ trọn vị ngọt thịt cá.",
                "Whole fresh sea bass steamed with julienned ginger, scallions, and light soy glaze.",
                "245000.00", "/images/menu/ca-chem-hap.jpg", false);
        seedDishIfMissing(catSeafood, "Cua rang me", "Tamarind Glazed Crab",
                "Cua thịt chắc rang sốt me chua ngọt đậm đà, dùng kèm bánh mì giòn.",
                "Meaty mud crab wok-tossed in rich sweet-and-tangy tamarind glaze with crusty bread.",
                "295000.00", "/images/menu/cua-rang-me.jpg", false);

        seedDishIfMissing(catRiceNoodleHotpot, "Cơm chiên hải sản", "Seafood Fried Rice",
                "Cơm chiên tơi hạt với tôm, mực, trứng và rau củ tươi xào lửa lớn.",
                "Fluffy wok-fried rice with shrimp, squid, golden egg, and crisp diced vegetables.",
                "125000.00", "/images/menu/com-chien-hai-san.jpg", false);
        seedDishIfMissing(catRiceNoodleHotpot, "Cơm chiên bò", "Beef Fried Rice",
                "Cơm chiên trứng thơm bùi ăn kèm thịt bò xào mềm và dưa cải muối.",
                "Fragrant egg fried rice topped with tender stir-fried beef and pickled mustard greens.",
                "118000.00", "/images/menu/com-chien-bo.jpg", false);
        seedDishIfMissing(catRiceNoodleHotpot, "Mì xào hải sản", "Stir-Fried Seafood Noodles",
                "Mì trứng xào giòn mềm cùng tôm, mực, cải thìa và nước sốt hào vừa miệng.",
                "Egg noodles wok-fried with shrimp, squid, bok choy, and savory oyster sauce.",
                "128000.00", "/images/menu/mi-xao-hai-san.jpg", false);
        seedDishIfMissing(catRiceNoodleHotpot, "Lẩu hải sản", "Spicy & Sour Seafood Hotpot",
                "Nồi lẩu hải sản chua cay thanh nhẹ gồm tôm, mực, nghêu, cá và rau tươi theo mùa.",
                "Aromatic hot-and-sour broth served with prawns, squid, clams, fish fillets, and fresh greens.",
                "320000.00", "/images/menu/lau-hai-san.jpg", true);
        seedDishIfMissing(catRiceNoodleHotpot, "Lẩu bò", "Vietnamese Beef Hotpot",
                "Lẩu bò nước dùng hầm xương thơm sả hồi, gồm bắp bò, gầu bò, nấm và rau xanh.",
                "Slow-simmered star anise beef broth served with sliced shank, brisket, mushrooms, and greens.",
                "310000.00", "/images/menu/lau-bo.jpg", false);

        seedDishIfMissing(catDessert, "Panna cotta xoài", "Mango Panna Cotta",
                "Panna cotta kem sữa mềm mịn phủ lớp sốt xoài chín thơm mát.",
                "Velvety chilled vanilla cream pudding finished with ripe mango coulis.",
                "48000.00", "/images/menu/panna-cotta-xoai.jpg", false);
        seedDishIfMissing(catDessert, "Chè khúc bạch", "Almond Panna Cotta Sweet Soup",
                "Chè khúc bạch hạnh nhân béo nhẹ ăn kèm nhãn tươi, hạnh nhân lát và nước đường phèn.",
                "Delicate almond jelly cubes served in chilled rock-sugar syrup with longan and toasted almonds.",
                "45000.00", "/images/menu/che-khuc-bach.jpg", false);
        seedDishIfMissing(catDessert, "Bánh flan", "Caramel Crème Flan",
                "Bánh flan trứng sữa mịn màng kết hợp caramel thơm dịu, ăn mát lạnh.",
                "Smooth baked egg custard glazed with amber caramel sauce.",
                "38000.00", "/images/menu/banh-flan.jpg", false);
        seedDishIfMissing(catDessert, "Kem vani", "Vanilla Bean Ice Cream",
                "Kem vani nguyên chất mềm mịn vị béo thanh, thích hợp cho mọi lứa tuổi.",
                "Creamy classic vanilla ice cream served chilled.",
                "42000.00", "/images/menu/kem-vani.jpg", false);
        seedDishIfMissing(catDessert, "Trái cây theo mùa", "Seasonal Fruit Platter",
                "Đĩa trái cây tươi cắt lát gồm dưa hấu, xoài, thanh long và nho theo mùa.",
                "Chilled assortment of freshly sliced watermelon, mango, dragon fruit, and grapes.",
                "65000.00", "/images/menu/trai-cay-theo-mua.jpg", false);

        seedDishIfMissing(catDrinks, "Nước cam tươi", "Fresh Orange Juice",
                "Nước cam vàng vắt nguyên chất giàu vitamin C, vị ngọt thanh tự nhiên.",
                "Freshly squeezed pure orange juice served over ice.",
                "45000.00", "/images/menu/nuoc-cam-tuoi.jpg", false);
        seedDishIfMissing(catDrinks, "Trà đào", "Iced Peach Tea",
                "Trà đen ủ lạnh thơm hương đào kèm lát đào giòn và lá bạc hà tươi.",
                "Chilled black tea infused with sweet peach syrup, crisp peach slices, and fresh mint.",
                "42000.00", "/images/menu/tra-dao.jpg", false);
        seedDishIfMissing(catDrinks, "Nước chanh", "Fresh Lemonade",
                "Nước chanh tươi pha đá mát lạnh giải khát tức thì.",
                "Zesty freshly squeezed limeade served chilled over ice.",
                "32000.00", "/images/menu/nuoc-chanh.jpg", false);
        seedDishIfMissing(catDrinks, "Sinh tố xoài", "Mango Smoothie",
                "Sinh tố xoài chín xay mịn cùng sữa tươi, vị ngọt thơm mát lạnh.",
                "Ripe tropical mango blended smooth with chilled milk and ice.",
                "52000.00", "/images/menu/sinh-to-xoai.jpg", false);
        seedDishIfMissing(catDrinks, "Nước suối", "Chilled Mineral Water",
                "Nước khoáng tinh khiết ướp lạnh phục vụ kèm đá và lát chanh.",
                "Pure chilled bottled mineral water served with ice and lime.",
                "20000.00", "/images/menu/nuoc-suoi.jpg", false);
    }

    private MenuCategory upsertCategory(String name, String nameEn, String description, String descriptionEn, int displayOrder) {
        MenuCategory category = categoryRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> new MenuCategory(name, description, displayOrder, true));
        boolean dirty = category.getId() == null;
        if (category.getNameEn() == null || category.getNameEn().isBlank()) {
            category.setNameEn(nameEn);
            dirty = true;
        }
        if (category.getDescriptionEn() == null || category.getDescriptionEn().isBlank()) {
            category.setDescriptionEn(descriptionEn);
            dirty = true;
        }
        return dirty ? categoryRepository.save(category) : category;
    }

    private void seedDishIfMissing(
            MenuCategory category, String name, String nameEn, String description, String descriptionEn,
            String priceVnd, String imagePath, boolean featured) {
        MenuItem item = itemRepository.findByNameIgnoreCase(name).orElse(null);
        if (item == null) {
            MenuItem created = new MenuItem(
                    category, name, description, new BigDecimal(priceVnd), imagePath, true, featured);
            created.setNameEn(nameEn);
            created.setDescriptionEn(descriptionEn);
            itemRepository.save(created);
        } else {
            boolean dirty = false;
            if (item.getNameEn() == null || item.getNameEn().isBlank()) {
                item.setNameEn(nameEn);
                dirty = true;
            }
            if (item.getDescriptionEn() == null || item.getDescriptionEn().isBlank()) {
                item.setDescriptionEn(descriptionEn);
                dirty = true;
            }
            if (dirty) {
                itemRepository.save(item);
            }
        }
    }

    private BigDecimal validateAndNormalizePrice(BigDecimal price) {
        if (price == null || price.compareTo(new BigDecimal("1000")) < 0) {
            throw new BusinessRuleException("Giá món ăn phải từ 1.000 VNĐ trở lên.");
        }
        return price.setScale(2, RoundingMode.HALF_UP);
    }

    private String sanitizeImagePath(String inputPath) {
        if (inputPath == null || inputPath.isBlank()) {
            return DEFAULT_FOOD_IMAGE;
        }
        String trimmed = inputPath.trim();
        if (trimmed.contains("..") || (!trimmed.startsWith("/images/menu/") && !trimmed.startsWith("/images/placeholders/"))) {
            throw new BusinessRuleException("Đường dẫn ảnh món ăn phải nằm trong thư mục ảnh nội bộ hợp lệ.");
        }
        return trimmed;
    }
}
