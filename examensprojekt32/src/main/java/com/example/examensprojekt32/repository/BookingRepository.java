package com.example.examensprojekt32.repository;

import com.example.examensprojekt32.model.Booking;
import com.example.examensprojekt32.model.BookingStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByStartTimeLessThanAndEndTimeGreaterThanAndStatusIn(
            LocalDateTime periodEnd,
            LocalDateTime periodStart,
            Collection<BookingStatus> statuses
    );

    @EntityGraph(attributePaths = {"customer", "treatments"})
    List<Booking> findByStartTimeGreaterThanEqualOrderByStartTimeAsc(
            LocalDateTime from
    );

    // US09 - Find kundens kommende aktive bookinger
    @EntityGraph(attributePaths = {"customer", "treatments"})
    List<Booking> findByCustomer_PhoneNumberAndStartTimeGreaterThanEqualAndStatusInOrderByStartTimeAsc(
            String phoneNumber,
            LocalDateTime from,
            Collection<BookingStatus> statuses
    );

    // US09 - Find den valgte booking
    @EntityGraph(attributePaths = {"customer", "treatments"})
    Optional<Booking> findByIdAndCustomer_PhoneNumber(
            Long id,
            String phoneNumber
    );

    // Tæl bookinger efter status og periode
    long countByStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(
            BookingStatus status,
            LocalDateTime from,
            LocalDateTime to
    );
}