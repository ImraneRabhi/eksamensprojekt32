package com.example.examensprojekt32.service;

import com.example.examensprojekt32.model.Booking;
import com.example.examensprojekt32.model.BookingStatus;
import com.example.examensprojekt32.repository.BookingRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class AvailabilityService {

    private static final int SLOT_INTERVAL_MINUTES = 30;

    private static final List<BookingStatus> ACTIVE_STATUSES =
            List.of(
                    BookingStatus.PENDING,
                    BookingStatus.CONFIRMED
            );

    private final CalendarService calendarService;
    private final BookingRepository bookingRepository;

    public AvailabilityService(
            CalendarService calendarService,
            BookingRepository bookingRepository
    ) {
        this.calendarService = calendarService;
        this.bookingRepository = bookingRepository;
    }

    // ========================================
    // HENT LEDIGE TIDER
    // ========================================

    public List<LocalTime> getAvailableTimes(
            LocalDate date,
            int durationMinutes
    ) {
        return getAvailableTimes(
                date,
                durationMinutes,
                LocalDateTime.now()
        );
    }

    List<LocalTime> getAvailableTimes(
            LocalDate date,
            int durationMinutes,
            LocalDateTime now
    ) {

        validateDuration(durationMinutes);
        validateDate(date, now);

        LocalDateTime periodStart = date.atStartOfDay();

        LocalDateTime periodEnd =
                date.plusDays(1).atStartOfDay();

        List<Booking> bookings =
                bookingRepository
                        .findByStartTimeLessThanAndEndTimeGreaterThanAndStatusIn(
                                periodEnd,
                                periodStart,
                                ACTIVE_STATUSES
                        );

        return calculateTimes(
                date,
                durationMinutes,
                bookings,
                now
        );
    }

    // ========================================
    // HENT ALLE TIDER
    // Bruges til grønne og røde tidspunkter
    // ========================================

    public List<LocalTime> getAllTimes(
            LocalDate date,
            int durationMinutes
    ) {
        return getAllTimes(
                date,
                durationMinutes,
                LocalDateTime.now()
        );
    }

    List<LocalTime> getAllTimes(
            LocalDate date,
            int durationMinutes,
            LocalDateTime now
    ) {

        validateDuration(durationMinutes);
        validateDate(date, now);

        return calculateTimes(
                date,
                durationMinutes,
                List.of(),
                now
        );
    }

    // ========================================
    // HENT LEDIGE DATOER
    // ========================================

    public List<LocalDate> getAvailableDates(
            int daysAhead,
            int durationMinutes
    ) {
        return getAvailableDates(
                daysAhead,
                durationMinutes,
                LocalDateTime.now()
        );
    }

    List<LocalDate> getAvailableDates(
            int daysAhead,
            int durationMinutes,
            LocalDateTime now
    ) {

        validateDuration(durationMinutes);

        if (daysAhead <= 0) {
            return List.of();
        }

        LocalDate today = now.toLocalDate();

        LocalDateTime periodStart =
                today.atStartOfDay();

        LocalDateTime periodEnd =
                today.plusDays(daysAhead).atStartOfDay();

        List<Booking> bookings =
                bookingRepository
                        .findByStartTimeLessThanAndEndTimeGreaterThanAndStatusIn(
                                periodEnd,
                                periodStart,
                                ACTIVE_STATUSES
                        );

        List<LocalDate> availableDates = new ArrayList<>();

        for (int i = 0; i < daysAhead; i++) {

            LocalDate date = today.plusDays(i);

            List<LocalTime> availableTimes =
                    calculateTimes(
                            date,
                            durationMinutes,
                            bookings,
                            now
                    );

            if (!availableTimes.isEmpty()) {
                availableDates.add(date);
            }
        }

        return availableDates;
    }

    // ========================================
    // BEREGN TIDSPUNKTER
    // ========================================

    private List<LocalTime> calculateTimes(
            LocalDate date,
            int durationMinutes,
            List<Booking> bookings,
            LocalDateTime now
    ) {

        LocalTime openingTime =
                calendarService.getStartTime(date);

        LocalTime closingTime =
                calendarService.getEndTime(date);

        if (openingTime == null || closingTime == null) {
            return List.of();
        }

        LocalDateTime candidateStart =
                date.atTime(openingTime);

        LocalDateTime closingDateTime =
                date.atTime(closingTime);

        List<LocalTime> availableTimes = new ArrayList<>();

        while (candidateStart.isBefore(closingDateTime)) {

            // Beregn behandlingens faktiske sluttidspunkt

            LocalDateTime candidateEnd =
                    candidateStart.plusMinutes(durationMinutes);

            // Behandlingen skal være færdig inden lukketid

            if (candidateEnd.isAfter(closingDateTime)) {
                break;
            }

            // Tidspunktet skal ligge i fremtiden
            // og hele behandlingen skal være ledig

            if (candidateStart.isAfter(now)
                    && !overlapsAnyBooking(
                    candidateStart,
                    candidateEnd,
                    bookings
            )) {

                availableTimes.add(
                        candidateStart.toLocalTime()
                );
            }

            candidateStart =
                    candidateStart.plusMinutes(
                            SLOT_INTERVAL_MINUTES
                    );
        }

        return availableTimes;
    }

    // ========================================
    // KONTROLLÉR OVERLAPPENDE BOOKINGER
    // ========================================

    private boolean overlapsAnyBooking(
            LocalDateTime start,
            LocalDateTime end,
            List<Booking> bookings
    ) {

        for (Booking booking : bookings) {

            boolean overlaps =
                    start.isBefore(booking.getEndTime())
                            && end.isAfter(booking.getStartTime());

            if (overlaps) {
                return true;
            }
        }

        return false;
    }

    // ========================================
    // VALIDERING
    // ========================================

    private void validateDuration(int durationMinutes) {

        if (durationMinutes <= 0) {
            throw new IllegalArgumentException(
                    "Behandlingens varighed skal være større end 0."
            );
        }
    }

    private void validateDate(
            LocalDate date,
            LocalDateTime now
    ) {

        if (date == null) {
            throw new IllegalArgumentException(
                    "Du skal vælge en dato."
            );
        }

        if (date.isBefore(now.toLocalDate())) {
            throw new IllegalArgumentException(
                    "Du kan ikke vælge en dato i fortiden."
            );
        }
    }
}