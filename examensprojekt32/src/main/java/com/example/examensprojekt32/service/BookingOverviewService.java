package com.example.examensprojekt32.service;

import com.example.examensprojekt32.model.Booking;
import com.example.examensprojekt32.repository.BookingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class BookingOverviewService {

    private final BookingRepository bookingRepository;

    public BookingOverviewService(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    public List<Booking> getUpcomingBookings() {
        return getUpcomingBookings(LocalDateTime.now());
    }

    // Viser bookinger fra starten af i dag, så dagens tidligere aftaler også kan ses
    List<Booking> getUpcomingBookings(LocalDateTime now) {
        return bookingRepository.findByStartTimeGreaterThanEqualOrderByStartTimeAsc(
                now.toLocalDate().atStartOfDay());
    }
}