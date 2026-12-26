package com.minhquan.busbooking.service;

import com.minhquan.busbooking.dto.TripRequest;
import com.minhquan.busbooking.entity.*;
import com.minhquan.busbooking.exception.ConflictException;
import com.minhquan.busbooking.exception.ResourceNotFoundException;
import com.minhquan.busbooking.repository.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ServiceTests {

    private final BusRepository busRepo = mock(BusRepository.class);
    private final RouteRepository routeRepo = mock(RouteRepository.class);
    private final TripRepository tripRepo = mock(TripRepository.class);

    @Test
    void createBusNormalizesPlate() {
        Bus bus = new Bus();
        bus.setLicensePlate("  51b-12345 ");
        when(busRepo.save(bus)).thenReturn(bus);

        Bus saved = new BusService(busRepo).create(bus);

        assertEquals("51B-12345", saved.getLicensePlate());
    }

    @Test
    void createBusRejectsDuplicatePlate() {
        Bus bus = new Bus();
        bus.setLicensePlate("51B-12345");
        when(busRepo.existsByLicensePlate("51B-12345")).thenReturn(true);

        assertThrows(ConflictException.class, () -> new BusService(busRepo).create(bus));
        verify(busRepo, never()).save(any());
    }

    @Test
    void findMissingRouteThrows() {
        when(routeRepo.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> new RouteService(routeRepo).findById(99L));
    }

    @Test
    void createTripRejectsOverlappingBus() {
        assertThrows(ConflictException.class, () -> createTripWithExisting(TripStatus.SCHEDULED));
        verify(tripRepo, never()).save(any());
    }

    @Test
    void cancelledTripDoesNotBlockBus() {
        createTripWithExisting(TripStatus.CANCELLED);
        verify(tripRepo).save(any());
    }

    private void createTripWithExisting(TripStatus status) {
        LocalDateTime start = LocalDateTime.of(2027, 1, 10, 8, 0);

        Route route = mock(Route.class);
        when(route.getDurationMinutes()).thenReturn(120);
        Bus bus = mock(Bus.class);
        when(bus.getId()).thenReturn(1L);
        when(routeRepo.findById(1L)).thenReturn(Optional.of(route));
        when(busRepo.findById(1L)).thenReturn(Optional.of(bus));

        Trip other = mock(Trip.class);
        when(other.getStatus()).thenReturn(status);
        when(other.getDepartureTime()).thenReturn(start.plusMinutes(30));
        when(other.getRoute()).thenReturn(route);
        when(tripRepo.findByBusIdAndDepartureTimeBetween(any(), any(), any()))
                .thenReturn(List.of(other));

        TripRequest req = mock(TripRequest.class);
        when(req.routeId()).thenReturn(1L);
        when(req.busId()).thenReturn(1L);
        when(req.departureTime()).thenReturn(start);

        new TripService(tripRepo, new RouteService(routeRepo), new BusService(busRepo)).create(req);
    }
}