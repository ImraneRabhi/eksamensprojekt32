package com.example.examensprojekt32.repository;

import com.example.examensprojekt32.model.Booking;
import com.example.examensprojekt32.model.BookingStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByStartTimeLessThanAndEndTimeGreaterThanAndStatusIn(
            LocalDateTime periodEnd,
            LocalDateTime periodStart,
            Collection<BookingStatus> statuses
    );

    // US04: kommende bookinger sorteret efter tid.
    // Kunde og behandlinger hentes i samme forespørgsel (undgår N+1-problemet).
    @EntityGraph(attributePaths = {"customer", "treatments"})
    List<Booking> findByStartTimeGreaterThanEqualOrderByStartTimeAsc(LocalDateTime from);

    long countByStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(
            BookingStatus status, LocalDateTime from, LocalDateTime to);
}