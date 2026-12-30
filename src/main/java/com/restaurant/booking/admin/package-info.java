@org.springframework.modulith.ApplicationModule(
        displayName = "Administration & Demo Bootstrap",
        allowedDependencies = {
                "shared", "auth", "restaurant", "diningtable", "menu",
                "reservation", "order", "payment", "notification", "messaging"
        }
)
package com.restaurant.booking.admin;
