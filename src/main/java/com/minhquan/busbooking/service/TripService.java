package com.minhquan.busbooking.service;

import com.minhquan.busbooking.dto.TripSearchResponse;
import java.time.LocalDate;
import com.minhquan.busbooking.dto.TripRequest;
import com.minhquan.busbooking.entity.Bus;
import com.minhquan.busbooking.entity.Route;
import com.minhquan.busbooking.entity.Trip;
import com.minhquan.busbooking.entity.TripStatus;
import com.minhquan.busbooking.exception.ConflictException;
import com.minhquan.busbooking.exception.ResourceNotFoundException;
import com.minhquan.busbooking.repository.TripRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TripService {

    private final TripRepository tripRepository;
    private final RouteService routeService;
    private final BusService busService;

    public TripService(TripRepository tripRepository, RouteService routeService, BusService busService) {
        this.tripRepository = tripRepository;
        this.routeService = routeService;
        this.busService = busService;
    }

    @Transactional(readOnly = true)
    public List<Trip> findAll() {
        return tripRepository.findAll(Sort.by("departureTime"));
    }

    @Transactional(readOnly = true)
    public Trip findById(Long id) {
        return tripRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyến có id = " + id));
    }

    @Transactional
    public Trip create(TripRequest req) {
        Route route = routeService.findById(req.routeId());
        Bus bus = busService.findById(req.busId());
        checkBusFree(bus, route, req.departureTime(), null);

        Trip trip = new Trip();
        apply(trip, route, bus, req);
        trip.setStatus(TripStatus.SCHEDULED);
        return tripRepository.save(trip);
    }

    @Transactional
    public Trip update(Long id, TripRequest req) {
        Trip trip = findById(id);
        Route route = routeService.findById(req.routeId());
        Bus bus = busService.findById(req.busId());
        checkBusFree(bus, route, req.departureTime(), id);

        apply(trip, route, bus, req);
        return tripRepository.save(trip);
    }

    @Transactional
    public Trip cancel(Long id) {
        Trip trip = findById(id);
        trip.setStatus(TripStatus.CANCELLED);
        return tripRepository.save(trip);
    }

    @Transactional
    public void delete(Long id) {
        findById(id);
        tripRepository.deleteById(id);
    }
    @Transactional(readOnly = true)
    public List<TripSearchResponse> search(String origin, String destination, LocalDate date) {
        LocalDateTime from = date.atStartOfDay();
        LocalDateTime now = LocalDateTime.now();
        if (from.isBefore(now)) {
            from = now; // hôm nay thì không hiện chuyến đã chạy
        }
        LocalDateTime to = date.plusDays(1).atStartOfDay();

        return tripRepository
                .search(TripStatus.SCHEDULED, origin.trim(), destination.trim(), from, to)
                .stream()
                .map(TripSearchResponse::from)
                .toList();
    }
    private void apply(Trip trip, Route route, Bus bus, TripRequest req) {
        trip.setRoute(route);
        trip.setBus(bus);
        trip.setDepartureTime(req.departureTime());
        trip.setPrice(req.price());
    }

    // Một xe không được chạy hai chuyến chồng giờ nhau
    private void checkBusFree(Bus bus, Route route, LocalDateTime start, Long excludeTripId) {
        LocalDateTime end = start.plusMinutes(route.getDurationMinutes());
        List<Trip> nearby = tripRepository.findByBusIdAndDepartureTimeBetween(
                bus.getId(), start.minusDays(2), end);

        for (Trip other : nearby) {
            if (other.getStatus() == TripStatus.CANCELLED) continue;
            if (excludeTripId != null && other.getId().equals(excludeTripId)) continue;

            LocalDateTime otherStart = other.getDepartureTime();
            LocalDateTime otherEnd = otherStart.plusMinutes(other.getRoute().getDurationMinutes());
            if (otherStart.isBefore(end) && otherEnd.isAfter(start)) {
                throw new ConflictException(
                        "Xe " + bus.getLicensePlate() + " đã có chuyến khác trong khoảng thời gian này");
            }
        }
    }
}