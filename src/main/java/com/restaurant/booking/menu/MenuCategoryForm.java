package com.restaurant.booking.menu;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class MenuCategoryForm {

    @NotBlank(message = "Vui lòng nhập tên danh mục.")
    @Size(min = 2, max = 100, message = "Tên danh mục phải từ 2 đến 100 ký tự.")
    private String name;

    @NotBlank(message = "Vui lòng nhập mô tả danh mục.")
    @Size(max = 500, message = "Mô tả tối đa 500 ký tự.")
    private String description;

    @NotNull(message = "Vui lòng nhập thứ tự hiển thị.")
    @Min(value = 1, message = "Thứ tự hiển thị tối thiểu là 1.")
    @Max(value = 999, message = "Thứ tự hiển thị tối đa là 999.")
    private Integer displayOrder = 1;

    private boolean active = true;

    public static MenuCategoryForm fromEntity(MenuCategory category) {
        MenuCategoryForm form = new MenuCategoryForm();
        form.setName(category.getName());
        form.setDescription(category.getDescription());
        form.setDisplayOrder(category.getDisplayOrder());
        form.setActive(category.isActive());
        return form;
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

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
