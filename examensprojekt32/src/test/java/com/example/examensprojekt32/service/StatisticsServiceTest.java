package com.example.examensprojekt32.service;

import com.example.examensprojekt32.dto.BookingStatistics;
import com.example.examensprojekt32.model.BookingStatus;
import com.example.examensprojekt32.repository.BookingRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatisticsServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @InjectMocks
    private StatisticsService statisticsService;

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 3);

    @Test
    void getStatistics_returnsCountsForCompletedAndNoShow() {
        when(bookingRepository.countByStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                eq(BookingStatus.COMPLETED), any(), any())).thenReturn(3L);
        when(bookingRepository.countByStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                eq(BookingStatus.NO_SHOW), any(), any())).thenReturn(1L);

        BookingStatistics result = statisticsService.getStatistics(
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), TODAY);

        assertEquals(3L, result.completed());
        assertEquals(1L, result.noShow());
    }

    @Test
    void getStatistics_includesWholeToDate() {
        // Perioden skal gå fra starten af "fra"-dagen til starten af dagen EFTER "til"
        statisticsService.getStatistics(
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), TODAY);

        LocalDateTime expectedStart = LocalDateTime.of(2026, 12, 1, 0, 0);
        LocalDateTime expectedEnd = LocalDateTime.of(2026, 12, 2, 0, 0);

        verify(bookingRepository).countByStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                BookingStatus.COMPLETED, expectedStart, expectedEnd);
        verify(bookingRepository).countByStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                BookingStatus.NO_SHOW, expectedStart, expectedEnd);
    }

    @Test
    void getStatistics_withoutPeriod_usesCurrentMonth() {
        BookingStatistics result = statisticsService.getStatistics(null, null, TODAY);

        assertEquals(LocalDate.of(2026, 12, 1), result.from());
        assertEquals(LocalDate.of(2026, 12, 31), result.to());
    }

    @Test
    void getStatistics_swapsDatesWhenFromIsAfterTo() {
        BookingStatistics result = statisticsService.getStatistics(
                LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1), TODAY);

        assertEquals(LocalDate.of(2026, 12, 1), result.from());
        assertEquals(LocalDate.of(2026, 12, 31), result.to());
    }
}