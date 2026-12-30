package com.restaurant.booking.menu;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class MenuItemForm {

    @NotNull(message = "Vui lòng chọn danh mục món ăn.")
    private Long categoryId;

    @NotBlank(message = "Vui lòng nhập tên món ăn.")
    @Size(min = 2, max = 150, message = "Tên món ăn phải từ 2 đến 150 ký tự.")
    private String name;

    @NotBlank(message = "Vui lòng nhập mô tả món ăn.")
    @Size(max = 1000, message = "Mô tả tối đa 1000 ký tự.")
    private String description;

    @NotNull(message = "Vui lòng nhập giá món ăn (VNĐ).")
    @DecimalMin(value = "1000", message = "Giá món tối thiểu là 1.000 VNĐ.")
    @DecimalMax(value = "50000000", message = "Giá món tối đa là 50.000.000 VNĐ.")
    @Digits(integer = 10, fraction = 2, message = "Giá món không đúng định dạng tiền tệ.")
    private BigDecimal price = new BigDecimal("95000.00");

    @Size(max = 255, message = "Đường dẫn ảnh tối đa 255 ký tự.")
    private String imagePath;

    private boolean available = true;
    private boolean featured = false;

    public static MenuItemForm fromEntity(MenuItem item) {
        MenuItemForm form = new MenuItemForm();
        form.setCategoryId(item.getCategory().getId());
        form.setName(item.getName());
        form.setDescription(item.getDescription());
        form.setPrice(item.getPrice());
        form.setImagePath(item.getImagePath());
        form.setAvailable(item.isAvailable());
        form.setFeatured(item.isFeatured());
        return form;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public boolean isFeatured() {
        return featured;
    }

    public void setFeatured(boolean featured) {
        this.featured = featured;
    }
}
