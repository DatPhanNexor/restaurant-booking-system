package com.restaurant.booking.shared.exception;

public class ReservationConflictException extends DomainException {

    public ReservationConflictException(String message) {
        super(message);
    }
}
