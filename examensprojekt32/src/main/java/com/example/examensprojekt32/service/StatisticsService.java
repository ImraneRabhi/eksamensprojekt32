package com.example.examensprojekt32.service;

import com.example.examensprojekt32.dto.BookingStatistics;
import com.example.examensprojekt32.model.BookingStatus;
import com.example.examensprojekt32.repository.BookingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@Transactional(readOnly = true)
public class StatisticsService {

    private final BookingRepository bookingRepository;

    public StatisticsService(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    public BookingStatistics getStatistics(LocalDate from, LocalDate to) {
        return getStatistics(from, to, LocalDate.now());
    }

    // Package-private overload, så testen kan styre "i dag"
    BookingStatistics getStatistics(LocalDate from, LocalDate to, LocalDate today) {
        // Standard: indeværende måned, hvis der ikke er valgt en periode
        if (from == null) {
            from = today.withDayOfMonth(1);
        }
        if (to == null) {
            to = today.withDayOfMonth(today.lengthOfMonth());
        }

        // Hvis datoerne er valgt i forkert rækkefølge, byttes de om
        if (from.isAfter(to)) {
            LocalDate temp = from;
            from = to;
            to = temp;
        }

        // Fra starten af "fra"-dagen til starten af dagen EFTER "til",
        // så hele "til"-dagen kommer med
        LocalDateTime periodStart = from.atStartOfDay();
        LocalDateTime periodEnd = to.plusDays(1).atStartOfDay();

        long completed = countByStatus(BookingStatus.COMPLETED, periodStart, periodEnd);
        long noShow = countByStatus(BookingStatus.NO_SHOW, periodStart, periodEnd);

        return new BookingStatistics(from, to, completed, noShow);
    }

    private long countByStatus(BookingStatus status, LocalDateTime start, LocalDateTime end) {
        return bookingRepository
                .countByStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(status, start, end);
    }
}