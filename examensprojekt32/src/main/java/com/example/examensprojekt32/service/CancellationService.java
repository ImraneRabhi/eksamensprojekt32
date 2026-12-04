package com.example.examensprojekt32.service;

import com.example.examensprojekt32.model.Booking;
import com.example.examensprojekt32.model.BookingStatus;
import com.example.examensprojekt32.repository.BookingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class CancellationService {

    private static final int CANCELLATION_HOURS = 24;

    private final BookingRepository bookingRepository;

    public CancellationService(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    // US09 - Hent booking via aflysningskode
    @Transactional(readOnly = true)
    public Booking getBooking(String token) {

        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException(
                    "Ugyldigt aflysningslink.");
        }

        return bookingRepository.findByCancellationToken(token)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Bookingen blev ikke fundet."));
    }

    // US09 - Kontrollér aflysningsregler
    public boolean canCancel(Booking booking) {

        boolean validStatus =
                booking.getStatus() == BookingStatus.PENDING
                        || booking.getStatus() == BookingStatus.CONFIRMED;

        boolean validTime =
                !booking.getStartTime().isBefore(
                        LocalDateTime.now()
                                .plusHours(CANCELLATION_HOURS));

        return validStatus && validTime;
    }

    // US09 - Aflys booking
    @Transactional
    public Booking cancelBooking(String token) {

        Booking booking = getBooking(token);

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new IllegalArgumentException(
                    "Bookingen er allerede aflyst.");
        }

        if (booking.getStatus() != BookingStatus.PENDING
                && booking.getStatus() != BookingStatus.CONFIRMED) {

            throw new IllegalArgumentException(
                    "Denne booking kan ikke aflyses.");
        }

        if (!canCancel(booking)) {
            throw new IllegalArgumentException(
                    "Bookingen skal aflyses mindst 24 timer før behandlingen.");
        }

        booking.setStatus(BookingStatus.CANCELLED);

        return bookingRepository.save(booking);
    }
}