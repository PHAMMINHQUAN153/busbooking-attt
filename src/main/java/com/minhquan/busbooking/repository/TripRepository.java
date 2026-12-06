package com.minhquan.busbooking.repository;

import com.minhquan.busbooking.entity.Trip;
import com.minhquan.busbooking.entity.TripStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface TripRepository extends JpaRepository<Trip, Long> {

    List<Trip> findByBusIdAndDepartureTimeBetween(Long busId, LocalDateTime from, LocalDateTime to);

    @Query("""
            select t from Trip t
            join fetch t.route r
            join fetch t.bus b
            where t.status = :status
              and r.origin = :origin
              and r.destination = :destination
              and t.departureTime >= :from
              and t.departureTime < :to
            order by t.departureTime
            """)
    List<Trip> search(@Param("status") TripStatus status,
                      @Param("origin") String origin,
                      @Param("destination") String destination,
                      @Param("from") LocalDateTime from,
                      @Param("to") LocalDateTime to);
}