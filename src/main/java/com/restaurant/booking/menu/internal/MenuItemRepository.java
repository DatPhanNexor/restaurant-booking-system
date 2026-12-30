package com.restaurant.booking.menu.internal;

import com.restaurant.booking.menu.MenuItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

    @Query("""
            SELECT m FROM MenuItem m
            JOIN FETCH m.category c
            WHERE c.active = true
              AND (:categoryId IS NULL OR c.id = :categoryId)
              AND (:keyword IS NULL OR LOWER(m.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(m.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(COALESCE(m.nameEn, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(COALESCE(m.descriptionEn, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY c.displayOrder ASC, m.featured DESC, m.name ASC
            """)
    List<MenuItem> searchPublicMenu(@Param("categoryId") Long categoryId, @Param("keyword") String keyword);

    @Query("""
            SELECT m FROM MenuItem m
            JOIN FETCH m.category c
            WHERE m.id = :id
            """)
    Optional<MenuItem> findDetailById(@Param("id") Long id);

    @Query("""
            SELECT m FROM MenuItem m
            JOIN FETCH m.category c
            WHERE m.id IN :ids
            """)
    List<MenuItem> findDetailsByIdIn(@Param("ids") Collection<Long> ids);

    @Query("""
            SELECT m FROM MenuItem m
            JOIN FETCH m.category c
            WHERE c.active = true AND m.available = true AND m.featured = true
            ORDER BY c.displayOrder ASC, m.id ASC
            """)
    List<MenuItem> findFeaturedAvailable();

    @Query("""
            SELECT m FROM MenuItem m
            JOIN FETCH m.category c
            ORDER BY c.displayOrder ASC, m.name ASC
            """)
    List<MenuItem> findAllWithCategory();

    Optional<MenuItem> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    long countByAvailableTrue();
}
