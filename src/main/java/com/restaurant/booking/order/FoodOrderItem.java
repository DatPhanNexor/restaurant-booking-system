package com.restaurant.booking.order;

import com.restaurant.booking.menu.MenuItem;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "food_order_items", indexes = {
        @Index(name = "idx_order_item_order", columnList = "food_order_id"),
        @Index(name = "idx_order_item_menu", columnList = "menu_item_id")
})
public class FoodOrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "food_order_id", nullable = false)
    private FoodOrder foodOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "menu_item_id", nullable = false)
    private MenuItem menuItem;

    @Column(name = "item_name_snapshot", nullable = false, length = 150)
    private String itemNameSnapshot;

    @Column(name = "unit_price_snapshot", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPriceSnapshot;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "line_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineTotal;

    protected FoodOrderItem() {
    }

    public FoodOrderItem(MenuItem menuItem, int quantity) {
        this.menuItem = menuItem;
        this.itemNameSnapshot = menuItem.getName();
        this.unitPriceSnapshot = menuItem.getPrice();
        this.quantity = quantity;
        this.lineTotal = menuItem.getPrice().multiply(BigDecimal.valueOf(quantity));
    }

    void setFoodOrder(FoodOrder foodOrder) {
        this.foodOrder = foodOrder;
    }

    public Long getId() {
        return id;
    }

    public FoodOrder getFoodOrder() {
        return foodOrder;
    }

    public MenuItem getMenuItem() {
        return menuItem;
    }

    public String getItemNameSnapshot() {
        return itemNameSnapshot;
    }

    public BigDecimal getUnitPriceSnapshot() {
        return unitPriceSnapshot;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getLineTotal() {
        return lineTotal;
    }
}
