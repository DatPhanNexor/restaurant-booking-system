package com.restaurant.booking.diningtable;

import java.util.Locale;

public enum SeatingZone {
    MAIN_HALL("Sảnh chính", "Main Dining Hall",
            "Không gian thoáng rộng, ánh sáng tự nhiên và bài trí hiện đại.",
            "Spacious central dining hall with natural light and modern table spacing.",
            "/images/dining-areas/main-hall.jpg"),
    WINDOW_VIEW("Cạnh cửa sổ", "Window Seating",
            "Bàn ngồi sát kính sáng thoáng, phù hợp hẹn hò và gặp gỡ thân mật.",
            "Bright window-side tables ideal for intimate lunches and relaxed evenings.",
            "/images/dining-areas/window-view.jpg"),
    GARDEN_TERRACE("Sân vườn xanh", "Garden Terrace",
            "Khu ngoài trời thoáng gió dưới giàn cây xanh nhẹ nhàng.",
            "Airy outdoor terrace surrounded by greenery for casual group dining.",
            "/images/dining-areas/garden-terrace.jpg"),
    PRIVATE_VIP("Phòng riêng VIP", "Private Dining Room",
            "Không gian riêng tư cao cấp cho gia đình và tiếp khách đối tác.",
            "Quiet private room tailored for family celebrations and business gatherings.",
            "/images/dining-areas/private-vip.jpg");

    private final String displayName;
    private final String displayNameEn;
    private final String shortDescription;
    private final String shortDescriptionEn;
    private final String defaultImageUrl;

    SeatingZone(String displayName, String displayNameEn, String shortDescription,
                String shortDescriptionEn, String defaultImageUrl) {
        this.displayName = displayName;
        this.displayNameEn = displayNameEn;
        this.shortDescription = shortDescription;
        this.shortDescriptionEn = shortDescriptionEn;
        this.defaultImageUrl = defaultImageUrl;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getLocalizedName(Locale locale) {
        return (locale != null && "en".equalsIgnoreCase(locale.getLanguage())) ? displayNameEn : displayName;
    }

    public String getShortDescription() {
        return shortDescription;
    }

    public String getLocalizedDescription(Locale locale) {
        return (locale != null && "en".equalsIgnoreCase(locale.getLanguage())) ? shortDescriptionEn : shortDescription;
    }

    public String getDefaultImageUrl() {
        return defaultImageUrl;
    }
}
