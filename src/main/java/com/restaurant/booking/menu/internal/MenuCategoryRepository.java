package com.restaurant.booking.menu.internal;

import com.restaurant.booking.menu.MenuCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MenuCategoryRepository extends JpaRepository<MenuCategory, Long> {

    List<MenuCategory> findByActiveTrueOrderByDisplayOrderAscNameAsc();

    List<MenuCategory> findAllByOrderByDisplayOrderAscNameAsc();

    Optional<MenuCategory> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
