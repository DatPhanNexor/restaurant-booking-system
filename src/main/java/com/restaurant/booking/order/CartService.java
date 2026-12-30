package com.restaurant.booking.order;

import com.restaurant.booking.menu.MenuItem;
import com.restaurant.booking.menu.MenuService;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Session-backed cart storing ONLY menuItemId -> quantity.
 * Prices and availability are NEVER trusted from session; every render and order submission
 * fetches authoritative MenuItem prices from MySQL via MenuService.
 */
@Service
public class CartService {

    public static final int MAX_QUANTITY_PER_ITEM = 20;
    private static final String CART_SESSION_KEY = "RBS_CART_ITEMS";
    private static final String CART_TOKEN_KEY = "RBS_CART_SUBMISSION_TOKEN";

    private final MenuService menuService;

    public CartService(MenuService menuService) {
        this.menuService = menuService;
    }

    @Transactional(readOnly = true)
    public void addItem(HttpSession session, Long menuItemId, int quantityToAdd) {
        if (quantityToAdd < 1 || quantityToAdd > MAX_QUANTITY_PER_ITEM) {
            throw new BusinessRuleException("Số lượng thêm vào giỏ phải từ 1 đến " + MAX_QUANTITY_PER_ITEM + ".");
        }
        MenuItem item = menuService.findItemDetailById(menuItemId)
                .orElseThrow(() -> new BusinessRuleException("Món ăn không tồn tại."));
        if (!item.isOrderable()) {
            throw new BusinessRuleException("Món '" + item.getName() + "' hiện tạm ngưng phục vụ và không thể đặt.");
        }

        Map<Long, Integer> items = getOrCreateMap(session);
        int updatedQty = items.getOrDefault(menuItemId, 0) + quantityToAdd;
        if (updatedQty > MAX_QUANTITY_PER_ITEM) {
            throw new BusinessRuleException(
                    "Mỗi món chỉ được đặt tối đa " + MAX_QUANTITY_PER_ITEM + " phần trong một đơn.");
        }
        items.put(menuItemId, updatedQty);
        session.setAttribute(CART_SESSION_KEY, items);
        ensureSubmissionToken(session);
    }

    @Transactional(readOnly = true)
    public void updateQuantity(HttpSession session, Long menuItemId, int newQuantity) {
        Map<Long, Integer> items = getOrCreateMap(session);
        if (newQuantity <= 0) {
            items.remove(menuItemId);
        } else {
            if (newQuantity > MAX_QUANTITY_PER_ITEM) {
                throw new BusinessRuleException("Số lượng tối đa cho mỗi món là " + MAX_QUANTITY_PER_ITEM + ".");
            }
            MenuItem item = menuService.findItemDetailById(menuItemId)
                    .orElseThrow(() -> new BusinessRuleException("Món ăn không tồn tại."));
            if (!item.isOrderable()) {
                items.remove(menuItemId);
                session.setAttribute(CART_SESSION_KEY, items);
                throw new BusinessRuleException("Món '" + item.getName() + "' hiện tạm ngưng phục vụ.");
            }
            items.put(menuItemId, newQuantity);
        }
        session.setAttribute(CART_SESSION_KEY, items);
    }

    public void removeItem(HttpSession session, Long menuItemId) {
        Map<Long, Integer> items = getOrCreateMap(session);
        items.remove(menuItemId);
        session.setAttribute(CART_SESSION_KEY, items);
    }

    public void clear(HttpSession session) {
        session.removeAttribute(CART_SESSION_KEY);
        session.setAttribute(CART_TOKEN_KEY, UUID.randomUUID().toString());
    }

    public Map<Long, Integer> getRawItems(HttpSession session) {
        if (session == null) {
            return Collections.emptyMap();
        }
        return new LinkedHashMap<>(getOrCreateMap(session));
    }

    public int getTotalQuantity(HttpSession session) {
        if (session == null) {
            return 0;
        }
        return getOrCreateMap(session).values().stream().mapToInt(Integer::intValue).sum();
    }

    public String ensureSubmissionToken(HttpSession session) {
        Object token = session.getAttribute(CART_TOKEN_KEY);
        if (token instanceof String s && !s.isBlank()) {
            return s;
        }
        String fresh = UUID.randomUUID().toString();
        session.setAttribute(CART_TOKEN_KEY, fresh);
        return fresh;
    }

    @Transactional(readOnly = true)
    public CartView buildCartView(HttpSession session) {
        Map<Long, Integer> raw = getOrCreateMap(session);
        if (raw.isEmpty()) {
            return new CartView(List.of(), 0, BigDecimal.ZERO);
        }

        Map<Long, MenuItem> itemsById = menuService.findItemDetailsByIds(raw.keySet());
        List<CartLineView> lines = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;
        int totalQty = 0;
        List<Long> missingIds = new ArrayList<>();

        for (Map.Entry<Long, Integer> entry : raw.entrySet()) {
            MenuItem item = itemsById.get(entry.getKey());
            if (item == null) {
                missingIds.add(entry.getKey());
                continue;
            }
            int qty = Math.min(Math.max(entry.getValue(), 1), MAX_QUANTITY_PER_ITEM);
            BigDecimal lineTotal = item.getPrice().multiply(BigDecimal.valueOf(qty));
            lines.add(new CartLineView(item, qty, lineTotal));
            totalAmount = totalAmount.add(lineTotal);
            totalQty += qty;
        }

        if (!missingIds.isEmpty()) {
            missingIds.forEach(raw::remove);
            session.setAttribute(CART_SESSION_KEY, raw);
        }

        return new CartView(lines, totalQty, totalAmount);
    }

    @SuppressWarnings("unchecked")
    private Map<Long, Integer> getOrCreateMap(HttpSession session) {
        Object attr = session.getAttribute(CART_SESSION_KEY);
        if (attr instanceof Map<?, ?> map) {
            Map<Long, Integer> result = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() instanceof Long key && entry.getValue() instanceof Integer val && val > 0) {
                    result.put(key, val);
                }
            }
            return result;
        }
        return new LinkedHashMap<>();
    }
}
