package com.example.examensprojekt32.service;

import com.example.examensprojekt32.model.Booking;
import com.example.examensprojekt32.model.BookingStatus;
import com.example.examensprojekt32.repository.BookingRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AvailabilityServiceTest {

    private CalendarService calendarService;
    private BookingRepository bookingRepository;
    private AvailabilityService availabilityService;

    private final LocalDate date =
            LocalDate.of(2026, 12, 2);

    private final LocalDateTime now =
            date.atTime(7, 0);

    private static final List<BookingStatus> ACTIVE_STATUSES =
            List.of(
                    BookingStatus.PENDING,
                    BookingStatus.CONFIRMED
            );

    @BeforeEach
    void setUp() {

        calendarService = mock(CalendarService.class);
        bookingRepository = mock(BookingRepository.class);

        availabilityService = new AvailabilityService(
                calendarService,
                bookingRepository
        );

        when(calendarService.getStartTime(date))
                .thenReturn(LocalTime.of(8, 0));

        when(calendarService.getEndTime(date))
                .thenReturn(LocalTime.of(15, 0));
    }

    // Hjælpemetode til eksisterende bookinger

    private void existingBooking(
            LocalTime start,
            LocalTime end
    ) {

        Booking booking = new Booking(
                date.atTime(start),
                date.atTime(end),
                BookingStatus.CONFIRMED
        );

        when(bookingRepository
                .findByStartTimeLessThanAndEndTimeGreaterThanAndStatusIn(
                        date.plusDays(1).atStartOfDay(),
                        date.atStartOfDay(),
                        ACTIVE_STATUSES
                ))
                .thenReturn(List.of(booking));
    }

    // ========================================
    // LEDIGE TIDER
    // ========================================

    @Test
    void canSelectAvailableTime() {

        List<LocalTime> times =
                availabilityService.getAvailableTimes(
                        date, 60, now);

        assertTrue(times.contains(LocalTime.of(9, 0)));
    }

    @Test
    void cannotSelectAlreadyBookedTime() {

        existingBooking(
                LocalTime.of(10, 0),
                LocalTime.of(11, 0)
        );

        List<LocalTime> times =
                availabilityService.getAvailableTimes(
                        date, 60, now);

        assertFalse(times.contains(LocalTime.of(10, 0)));
    }

    // ========================================
    // OVERLAPPENDE BEHANDLINGER
    // ========================================

    @Test
    void canBook30MinutesBeforeExistingBooking() {

        existingBooking(
                LocalTime.of(10, 0),
                LocalTime.of(11, 0)
        );

        List<LocalTime> times =
                availabilityService.getAvailableTimes(
                        date, 30, now);

        assertTrue(times.contains(LocalTime.of(9, 0)));
    }

    @Test
    void canBook60MinutesBeforeExistingBooking() {

        existingBooking(
                LocalTime.of(10, 0),
                LocalTime.of(11, 0)
        );

        List<LocalTime> times =
                availabilityService.getAvailableTimes(
                        date, 60, now);

        assertTrue(times.contains(LocalTime.of(9, 0)));
    }

    @Test
    void cannotBook90MinutesBeforeExistingBooking() {

        existingBooking(
                LocalTime.of(10, 0),
                LocalTime.of(11, 0)
        );

        List<LocalTime> times =
                availabilityService.getAvailableTimes(
                        date, 90, now);

        assertFalse(times.contains(LocalTime.of(9, 0)));
    }

    @Test
    void cannotBook105MinutesBeforeExistingBooking() {

        existingBooking(
                LocalTime.of(10, 0),
                LocalTime.of(11, 0)
        );

        List<LocalTime> times =
                availabilityService.getAvailableTimes(
                        date, 105, now);

        assertFalse(times.contains(LocalTime.of(9, 0)));
    }

    @Test
    void canBook105MinutesWhenEntirePeriodIsAvailable() {

        existingBooking(
                LocalTime.of(10, 0),
                LocalTime.of(11, 0)
        );

        List<LocalTime> times =
                availabilityService.getAvailableTimes(
                        date, 105, now);

        assertTrue(times.contains(LocalTime.of(8, 0)));
        assertTrue(times.contains(LocalTime.of(11, 0)));
    }

    @Test
    void entire105MinuteBookingPeriodIsOccupied() {

        existingBooking(
                LocalTime.of(9, 0),
                LocalTime.of(10, 45)
        );

        List<LocalTime> times =
                availabilityService.getAvailableTimes(
                        date, 30, now);

        assertFalse(times.contains(LocalTime.of(9, 0)));
        assertFalse(times.contains(LocalTime.of(9, 30)));
        assertFalse(times.contains(LocalTime.of(10, 0)));
        assertFalse(times.contains(LocalTime.of(10, 30)));

        assertTrue(times.contains(LocalTime.of(11, 0)));
    }

    @Test
    void canBookImmediatelyAfterExistingBooking() {

        existingBooking(
                LocalTime.of(10, 0),
                LocalTime.of(11, 0)
        );

        List<LocalTime> times =
                availabilityService.getAvailableTimes(
                        date, 60, now);

        assertTrue(times.contains(LocalTime.of(11, 0)));
    }

    // ========================================
    // RØDE OG GRØNNE TIDSPUNKTER
    // ========================================

    @Test
    void bookedTimesAreStillIncludedInAllTimes() {

        existingBooking(
                LocalTime.of(10, 0),
                LocalTime.of(11, 0)
        );

        List<LocalTime> allTimes =
                availabilityService.getAllTimes(
                        date, 60, now);

        List<LocalTime> availableTimes =
                availabilityService.getAvailableTimes(
                        date, 60, now);

        assertTrue(allTimes.contains(LocalTime.of(10, 0)));

        assertFalse(
                availableTimes.contains(LocalTime.of(10, 0))
        );
    }

    // ========================================
    // ARBEJDSTID
    // ========================================

    @Test
    void cannotBookAfterClosingTime() {

        List<LocalTime> times =
                availabilityService.getAvailableTimes(
                        date, 105, now);

        assertTrue(times.contains(LocalTime.of(13, 0)));

        assertFalse(times.contains(LocalTime.of(13, 30)));
        assertFalse(times.contains(LocalTime.of(14, 0)));
        assertFalse(times.contains(LocalTime.of(14, 30)));
    }

    @Test
    void canFinishExactlyAtClosingTime() {

        List<LocalTime> times =
                availabilityService.getAvailableTimes(
                        date, 60, now);

        assertTrue(times.contains(LocalTime.of(14, 0)));
    }

    @Test
    void cannotBookOnClosedDay() {

        when(calendarService.getStartTime(date))
                .thenReturn(null);

        when(calendarService.getEndTime(date))
                .thenReturn(null);

        List<LocalTime> times =
                availabilityService.getAvailableTimes(
                        date, 60, now);

        assertTrue(times.isEmpty());
    }

    @Test
    void cannotBookTimeInThePast() {

        LocalDateTime currentTime =
                date.atTime(10, 15);

        List<LocalTime> times =
                availabilityService.getAvailableTimes(
                        date, 60, currentTime);

        assertFalse(times.contains(LocalTime.of(8, 0)));
        assertFalse(times.contains(LocalTime.of(9, 0)));
        assertFalse(times.contains(LocalTime.of(10, 0)));

        assertTrue(times.contains(LocalTime.of(10, 30)));
    }

    // ========================================
    // BOOKINGSTATUS
    // ========================================

    @Test
    void onlyPendingAndConfirmedBookingsBlockTimes() {

        availabilityService.getAvailableTimes(
                date, 60, now);

        verify(bookingRepository)
                .findByStartTimeLessThanAndEndTimeGreaterThanAndStatusIn(
                        date.plusDays(1).atStartOfDay(),
                        date.atStartOfDay(),
                        List.of(
                                BookingStatus.PENDING,
                                BookingStatus.CONFIRMED
                        )
                );
    }

    // ========================================
    // VALIDERING
    // ========================================

    @Test
    void cannotBookWithInvalidDuration() {

        assertThrows(
                IllegalArgumentException.class,
                () -> availabilityService.getAvailableTimes(
                        date, 0, now)
        );
    }

    @Test
    void cannotBookDateInThePast() {

        assertThrows(
                IllegalArgumentException.class,
                () -> availabilityService.getAvailableTimes(
                        date.minusDays(1), 60, now)
        );
    }
}