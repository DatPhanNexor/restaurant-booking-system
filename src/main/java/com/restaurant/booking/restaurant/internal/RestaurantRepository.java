package com.restaurant.booking.restaurant.internal;

import com.restaurant.booking.restaurant.Restaurant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {

    Optional<Restaurant> findFirstByOrderByIdAsc();
}
