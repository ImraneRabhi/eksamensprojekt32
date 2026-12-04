package com.example.examensprojekt32.service;

import com.example.examensprojekt32.model.Booking;
import com.example.examensprojekt32.model.BookingStatus;
import com.example.examensprojekt32.repository.BookingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CancellationService {

    private static final int CANCELLATION_HOURS = 24;

    private static final List<BookingStatus> ACTIVE_STATUSES =
            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);

    private final BookingRepository bookingRepository;

    public CancellationService(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    // US09 - Find kundens bookinger via telefonnummer
    @Transactional(readOnly = true)
    public List<Booking> findBookings(String phoneNumber) {

        validatePhoneNumber(phoneNumber);

        List<Booking> bookings = bookingRepository
                .findByCustomer_PhoneNumberAndStartTimeGreaterThanEqualAndStatusInOrderByStartTimeAsc(
                        phoneNumber.trim(),
                        LocalDateTime.now(),
                        ACTIVE_STATUSES
                );

        if (bookings.isEmpty()) {
            throw new IllegalArgumentException(
                    "Der blev ikke fundet nogen kommende bookinger.");
        }

        return bookings;
    }

    // US09 - Kontrollér aflysningsregler
    public boolean canCancel(Booking booking) {

        return ACTIVE_STATUSES.contains(booking.getStatus())
                && !booking.getStartTime().isBefore(
                LocalDateTime.now().plusHours(CANCELLATION_HOURS)
        );
    }

    // US09 - Aflys den valgte booking
    @Transactional
    public Booking cancelBooking(Long bookingId, String phoneNumber) {

        validatePhoneNumber(phoneNumber);

        Booking booking = bookingRepository
                .findByIdAndCustomer_PhoneNumber(
                        bookingId,
                        phoneNumber.trim()
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "Bookingen blev ikke fundet."));

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new IllegalArgumentException(
                    "Bookingen er allerede aflyst.");
        }

        if (!ACTIVE_STATUSES.contains(booking.getStatus())) {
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

    private void validatePhoneNumber(String phoneNumber) {

        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new IllegalArgumentException(
                    "Du skal indtaste dit telefonnummer.");
        }
    }
}