package com.restaurant.booking.diningtable;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class TableFormRequest {

    @NotBlank(message = "Vui lòng nhập mã bàn.")
    @Pattern(regexp = "^[A-Za-z0-9_-]{2,20}$", message = "Mã bàn chỉ gồm chữ, số, gạch nối (2–20 ký tự).")
    private String tableCode;

    @NotBlank(message = "Vui lòng nhập tên bàn.")
    @Size(min = 2, max = 100, message = "Tên bàn phải từ 2 đến 100 ký tự.")
    private String name;

    @NotNull(message = "Vui lòng chọn khu vực ngồi.")
    private SeatingZone zone = SeatingZone.MAIN_HALL;

    @NotNull(message = "Vui lòng nhập sức chứa.")
    @Min(value = 1, message = "Sức chứa tối thiểu là 1 khách.")
    @Max(value = 20, message = "Sức chứa tối đa cho một bàn là 20 khách.")
    private Integer capacity = 4;

    @NotBlank(message = "Vui lòng nhập mô tả ngắn về bàn.")
    @Size(max = 1000, message = "Mô tả tối đa 1000 ký tự.")
    private String description;

    @Size(max = 255, message = "Đường dẫn ảnh tối đa 255 ký tự.")
    private String imageUrl;

    private boolean active = true;

    public static TableFormRequest fromEntity(DiningTable table) {
        TableFormRequest dto = new TableFormRequest();
        dto.setTableCode(table.getTableCode());
        dto.setName(table.getName());
        dto.setZone(table.getZone());
        dto.setCapacity(table.getCapacity());
        dto.setDescription(table.getDescription());
        dto.setImageUrl(table.getImageUrl());
        dto.setActive(table.isActive());
        return dto;
    }

    public String getTableCode() {
        return tableCode;
    }

    public void setTableCode(String tableCode) {
        this.tableCode = tableCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public SeatingZone getZone() {
        return zone;
    }

    public void setZone(SeatingZone zone) {
        this.zone = zone;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
