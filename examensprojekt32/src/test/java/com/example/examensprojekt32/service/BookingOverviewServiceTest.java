package com.example.examensprojekt32.service;

import com.example.examensprojekt32.model.Booking;
import com.example.examensprojekt32.model.BookingStatus;
import com.example.examensprojekt32.repository.BookingRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingOverviewServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @InjectMocks
    private BookingOverviewService bookingOverviewService;

    private final LocalDateTime now = LocalDateTime.of(2026, 12, 1, 14, 30);
    private final LocalDateTime startOfToday = LocalDateTime.of(2026, 12, 1, 0, 0);

    @Test
    void returnsBookingsFromStartOfToday() {
        Booking booking = new Booking(
                startOfToday.withHour(10), startOfToday.withHour(11), BookingStatus.CONFIRMED);

        when(bookingRepository.findByStartTimeGreaterThanEqualOrderByStartTimeAsc(startOfToday))
                .thenReturn(List.of(booking));

        List<Booking> result = bookingOverviewService.getUpcomingBookings(now);

        assertEquals(List.of(booking), result);
    }

    @Test
    void noBookingsGivesEmptyList() {
        when(bookingRepository.findByStartTimeGreaterThanEqualOrderByStartTimeAsc(startOfToday))
                .thenReturn(List.of());

        assertTrue(bookingOverviewService.getUpcomingBookings(now).isEmpty());
    }
}