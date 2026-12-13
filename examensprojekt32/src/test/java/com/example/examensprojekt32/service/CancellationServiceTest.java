package com.example.examensprojekt32.service;

import com.example.examensprojekt32.model.Booking;
import com.example.examensprojekt32.model.BookingStatus;
import com.example.examensprojekt32.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CancellationServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @InjectMocks
    private CancellationService cancellationService;

    private Booking booking;

    private static final String PHONE_NUMBER = "12345678";
    private static final Long BOOKING_ID = 1L;

    @BeforeEach
    void setUp() {

        LocalDateTime startTime =
                LocalDateTime.now().plusHours(48);

        booking = new Booking(
                startTime,
                startTime.plusHours(1),
                BookingStatus.CONFIRMED
        );
    }

    // Test 1 - Find bookinger via telefonnummer
    @Test
    void shouldFindBookingsByPhoneNumber() {

        when(bookingRepository
                .findByCustomer_PhoneNumberAndStartTimeGreaterThanEqualAndStatusInOrderByStartTimeAsc(
                        eq(PHONE_NUMBER),
                        any(LocalDateTime.class),
                        eq(List.of(
                                BookingStatus.PENDING,
                                BookingStatus.CONFIRMED
                        ))
                ))
                .thenReturn(List.of(booking));

        List<Booking> result =
                cancellationService.findBookings(PHONE_NUMBER);

        assertEquals(1, result.size());
        assertEquals(booking, result.get(0));
    }

    // Test 2 - Ingen bookinger fundet
    @Test
    void shouldRejectWhenNoBookingsAreFound() {

        when(bookingRepository
                .findByCustomer_PhoneNumberAndStartTimeGreaterThanEqualAndStatusInOrderByStartTimeAsc(
                        eq(PHONE_NUMBER),
                        any(LocalDateTime.class),
                        anyCollection()
                ))
                .thenReturn(List.of());

        assertThrows(
                IllegalArgumentException.class,
                () -> cancellationService.findBookings(PHONE_NUMBER)
        );
    }

    // Test 3 - Aflysning mere end 24 timer før
    @Test
    void shouldAllowCancellationMoreThan24HoursBefore() {

        assertTrue(cancellationService.canCancel(booking));
    }

    // Test 4 - Aflysning mindre end 24 timer før
    @Test
    void shouldRejectCancellationLessThan24HoursBefore() {

        booking.setStartTime(
                LocalDateTime.now().plusHours(12)
        );

        assertFalse(cancellationService.canCancel(booking));
    }

    // Test 5 - Gennemfør aflysning
    @Test
    void shouldCancelBookingSuccessfully() {

        when(bookingRepository.findByIdAndCustomer_PhoneNumber(
                BOOKING_ID, PHONE_NUMBER))
                .thenReturn(Optional.of(booking));

        when(bookingRepository.save(booking))
                .thenReturn(booking);

        Booking result = cancellationService.cancelBooking(
                BOOKING_ID,
                PHONE_NUMBER
        );

        assertEquals(BookingStatus.CANCELLED, result.getStatus());

        verify(bookingRepository).save(booking);
    }

    // Test 6 - Booking er allerede aflyst
    @Test
    void shouldRejectAlreadyCancelledBooking() {

        booking.setStatus(BookingStatus.CANCELLED);

        when(bookingRepository.findByIdAndCustomer_PhoneNumber(
                BOOKING_ID, PHONE_NUMBER))
                .thenReturn(Optional.of(booking));

        assertThrows(
                IllegalArgumentException.class,
                () -> cancellationService.cancelBooking(
                        BOOKING_ID,
                        PHONE_NUMBER
                )
        );

        verify(bookingRepository, never()).save(any(Booking.class));
    }

    // Test 7 - Forkert telefonnummer
    @Test
    void shouldRejectBookingWithWrongPhoneNumber() {

        when(bookingRepository.findByIdAndCustomer_PhoneNumber(
                BOOKING_ID, "87654321"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> cancellationService.cancelBooking(
                        BOOKING_ID,
                        "87654321"
                )
        );

        verify(bookingRepository, never()).save(any(Booking.class));
    }

    // Test 8 - Tomt telefonnummer
    @Test
    void shouldRejectEmptyPhoneNumber() {

        assertThrows(
                IllegalArgumentException.class,
                () -> cancellationService.findBookings("")
        );

        verifyNoInteractions(bookingRepository);
    }

    // Test 9 - Aflysning må ikke gemmes ved mindre end 24 timer
    @Test
    void shouldNotCancelBookingLessThan24HoursBefore() {

        booking.setStartTime(
                LocalDateTime.now().plusHours(12)
        );

        when(bookingRepository.findByIdAndCustomer_PhoneNumber(
                BOOKING_ID, PHONE_NUMBER))
                .thenReturn(Optional.of(booking));

        assertThrows(
                IllegalArgumentException.class,
                () -> cancellationService.cancelBooking(
                        BOOKING_ID,
                        PHONE_NUMBER
                )
        );

        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());

        verify(bookingRepository, never()).save(any(Booking.class));
    }
}