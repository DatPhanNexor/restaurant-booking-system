@org.springframework.modulith.ApplicationModule(
        displayName = "Customer Notifications",
        allowedDependencies = {"shared", "auth", "reservation", "order", "payment"}
)
package com.restaurant.booking.notification;
