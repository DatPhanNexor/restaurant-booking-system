package com.restaurant.booking.restaurant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalTime;

@Entity
@Table(name = "restaurants")
public class Restaurant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "tagline", nullable = false, length = 200)
    private String tagline;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "address", nullable = false, length = 255)
    private String address;

    @Column(name = "phone", nullable = false, length = 30)
    private String phone;

    @Column(name = "email", nullable = false, length = 150)
    private String email;

    @Column(name = "opening_time", nullable = false)
    private LocalTime openingTime = LocalTime.of(10, 0);

    @Column(name = "closing_time", nullable = false)
    private LocalTime closingTime = LocalTime.of(22, 0);

    @Column(name = "reservation_duration_minutes", nullable = false)
    private int reservationDurationMinutes = 90;

    @Column(name = "cancellation_deadline_minutes", nullable = false)
    private int cancellationDeadlineMinutes = 60;

    @Column(name = "max_advance_days", nullable = false)
    private int maxAdvanceDays = 30;

    @Column(name = "policy_summary", nullable = false, columnDefinition = "TEXT")
    private String policySummary;

    protected Restaurant() {
    }

    public Restaurant(String name, String tagline, String description, String address,
                      String phone, String email, LocalTime openingTime, LocalTime closingTime,
                      int reservationDurationMinutes, int cancellationDeadlineMinutes,
                      int maxAdvanceDays, String policySummary) {
        this.name = name;
        this.tagline = tagline;
        this.description = description;
        this.address = address;
        this.phone = phone;
        this.email = email;
        this.openingTime = openingTime;
        this.closingTime = closingTime;
        this.reservationDurationMinutes = reservationDurationMinutes;
        this.cancellationDeadlineMinutes = cancellationDeadlineMinutes;
        this.maxAdvanceDays = maxAdvanceDays;
        this.policySummary = policySummary;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTagline() {
        return tagline;
    }

    public void setTagline(String tagline) {
        this.tagline = tagline;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public LocalTime getOpeningTime() {
        return openingTime;
    }

    public void setOpeningTime(LocalTime openingTime) {
        this.openingTime = openingTime;
    }

    public LocalTime getClosingTime() {
        return closingTime;
    }

    public void setClosingTime(LocalTime closingTime) {
        this.closingTime = closingTime;
    }

    public int getReservationDurationMinutes() {
        return reservationDurationMinutes;
    }

    public void setReservationDurationMinutes(int reservationDurationMinutes) {
        this.reservationDurationMinutes = reservationDurationMinutes;
    }

    public int getCancellationDeadlineMinutes() {
        return cancellationDeadlineMinutes;
    }

    public void setCancellationDeadlineMinutes(int cancellationDeadlineMinutes) {
        this.cancellationDeadlineMinutes = cancellationDeadlineMinutes;
    }

    public int getMaxAdvanceDays() {
        return maxAdvanceDays;
    }

    public void setMaxAdvanceDays(int maxAdvanceDays) {
        this.maxAdvanceDays = maxAdvanceDays;
    }

    public String getPolicySummary() {
        return policySummary;
    }

    public void setPolicySummary(String policySummary) {
        this.policySummary = policySummary;
    }
}
