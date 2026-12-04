package com.example.examensprojekt32.repository;

import com.example.examensprojekt32.model.Booking;
import com.example.examensprojekt32.model.BookingStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository
        extends JpaRepository<Booking, Long> {

    List<Booking> findByStartTimeLessThanAndEndTimeGreaterThanAndStatusIn(
            LocalDateTime periodEnd,
            LocalDateTime periodStart,
            Collection<BookingStatus> statuses
    );

    // US04 - Kommende bookinger
    @EntityGraph(attributePaths = {"customer", "treatments"})
    List<Booking> findByStartTimeGreaterThanEqualOrderByStartTimeAsc(
            LocalDateTime from
    );

    // US09 - Find booking via aflysningskode
    @EntityGraph(attributePaths = {"customer", "treatments"})
    Optional<Booking> findByCancellationToken(
            String cancellationToken
    );
}