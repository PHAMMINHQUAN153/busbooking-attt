package com.minhquan.busbooking.dto;

import com.minhquan.busbooking.entity.Trip;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TripSearchResponse(
        Long id,
        String origin,
        String destination,
        String licensePlate,
        String busType,
        int totalSeats,
        LocalDateTime departureTime,
        LocalDateTime arrivalTime,
        BigDecimal price
) {

    public static TripSearchResponse from(Trip trip) {
        return new TripSearchResponse(
                trip.getId(),
                trip.getRoute().getOrigin(),
                trip.getRoute().getDestination(),
                trip.getBus().getLicensePlate(),
                trip.getBus().getBusType(),
                trip.getBus().getTotalSeats(),
                trip.getDepartureTime(),
                trip.getDepartureTime().plusMinutes(trip.getRoute().getDurationMinutes()),
                trip.getPrice()
        );
    }
}