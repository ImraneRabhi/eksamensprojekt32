package com.example.examensprojekt32.service;

import com.example.examensprojekt32.dto.BookingRequest;
import com.example.examensprojekt32.model.Booking;
import com.example.examensprojekt32.model.BookingStatus;
import com.example.examensprojekt32.model.Customer;
import com.example.examensprojekt32.model.Treatment;
import com.example.examensprojekt32.model.WorkingDay;
import com.example.examensprojekt32.repository.BookingRepository;
import com.example.examensprojekt32.repository.CustomerRepository;
import com.example.examensprojekt32.repository.TreatmentRepository;
import com.example.examensprojekt32.repository.WorkingDayRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class BookingServiceTest {

    private TreatmentProvider treatmentProvider;
    private TreatmentRepository treatmentRepository;
    private CustomerRepository customerRepository;
    private BookingRepository bookingRepository;
    private AvailabilityService availabilityService;
    private WorkingDayRepository workingDayRepository;

    private BookingService bookingService;

    @BeforeEach
    void setUp() {

        treatmentProvider = mock(TreatmentProvider.class);
        treatmentRepository = mock(TreatmentRepository.class);
        customerRepository = mock(CustomerRepository.class);
        bookingRepository = mock(BookingRepository.class);
        availabilityService = mock(AvailabilityService.class);
        workingDayRepository = mock(WorkingDayRepository.class);

        bookingService = new BookingService(
                treatmentProvider,
                treatmentRepository,
                customerRepository,
                bookingRepository,
                availabilityService,
                workingDayRepository
        );
    }

    // ========================================
    // US02 - VALG AF BEHANDLINGER
    // ========================================

    @Test
    void calculateTotalPriceForHijama() {

        TreatmentData hijama = mock(TreatmentData.class);

        when(hijama.getPrice())
                .thenReturn(new BigDecimal("400.00"));

        doReturn(List.of(hijama))
                .when(treatmentProvider)
                .getSelectedTreatments(List.of(1L));

        BigDecimal result =
                bookingService.calculateTotalPrice(List.of(1L));

        assertEquals(new BigDecimal("400.00"), result);
    }

    @Test
    void calculateTotalPriceForBothTreatments() {

        TreatmentData hijama = mock(TreatmentData.class);
        TreatmentData massage = mock(TreatmentData.class);

        when(hijama.getPrice())
                .thenReturn(new BigDecimal("400.00"));

        when(massage.getPrice())
                .thenReturn(new BigDecimal("300.00"));

        doReturn(List.of(hijama, massage))
                .when(treatmentProvider)
                .getSelectedTreatments(List.of(1L, 2L));

        BigDecimal result =
                bookingService.calculateTotalPrice(List.of(1L, 2L));

        assertEquals(new BigDecimal("700.00"), result);
    }

    @Test
    void calculateTotalDurationForBothTreatments() {

        TreatmentData hijama = mock(TreatmentData.class);
        TreatmentData massage = mock(TreatmentData.class);

        when(hijama.getDurationMinutes()).thenReturn(60);
        when(massage.getDurationMinutes()).thenReturn(30);

        doReturn(List.of(hijama, massage))
                .when(treatmentProvider)
                .getSelectedTreatments(List.of(1L, 2L));

        int result =
                bookingService.calculateDuration(List.of(1L, 2L));

        assertEquals(90, result);
    }

    @Test
    void canSelectMassage() {

        TreatmentData massage = mock(TreatmentData.class);

        when(massage.getPrice())
                .thenReturn(new BigDecimal("300.00"));

        when(massage.getDurationMinutes()).thenReturn(30);

        doReturn(List.of(massage))
                .when(treatmentProvider)
                .getSelectedTreatments(List.of(2L));

        assertEquals(List.of(massage),
                bookingService.getSelectedTreatments(List.of(2L)));

        assertEquals(new BigDecimal("300.00"),
                bookingService.calculateTotalPrice(List.of(2L)));

        assertEquals(30,
                bookingService.calculateDuration(List.of(2L)));
    }

    @Test
    void cannotSelectEmptyTreatments() {

        assertThrows(IllegalArgumentException.class,
                () -> bookingService.getSelectedTreatments(List.of()));

        verifyNoInteractions(treatmentProvider);
    }

    @Test
    void cannotSelectInvalidTreatment() {

        doReturn(List.of())
                .when(treatmentProvider)
                .getSelectedTreatments(List.of(999L));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.getSelectedTreatments(List.of(999L))
        );

        assertEquals("Ugyldigt behandlingsvalg.",
                exception.getMessage());
    }

    // ========================================
    // US06 - OPRETTELSE AF BOOKING
    // ========================================

    @Test
    void canCreateBooking() {

        LocalDate date = LocalDate.now().plusDays(1);
        LocalTime time = LocalTime.of(10, 0);

        Treatment hijama = mock(Treatment.class);

        when(hijama.getDurationMinutes()).thenReturn(60);

        doReturn(List.of(hijama))
                .when(treatmentProvider)
                .getSelectedTreatments(List.of(1L));

        when(treatmentRepository.findAllById(List.of(1L)))
                .thenReturn(List.of(hijama));

        when(workingDayRepository.findByDayOfWeekForUpdate(
                date.getDayOfWeek()))
                .thenReturn(Optional.of(mock(WorkingDay.class)));

        when(availabilityService.getAvailableTimes(date, 60))
                .thenReturn(List.of(time));

        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(bookingRepository.save(any(Booking.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BookingRequest request = new BookingRequest(
                "Test Kunde",
                "12345678",
                "test@example.com"
        );

        Booking booking = bookingService.createBooking(
                List.of(1L), date, time, request);

        assertNotNull(booking);

        assertEquals(date.atTime(10, 0),
                booking.getStartTime());

        assertEquals(date.atTime(11, 0),
                booking.getEndTime());

        assertEquals(BookingStatus.PENDING,
                booking.getStatus());

        assertEquals("Test Kunde",
                booking.getCustomer().getName());

        assertEquals("12345678",
                booking.getCustomer().getPhoneNumber());

        assertEquals("test@example.com",
                booking.getCustomer().getEmail());

        assertEquals(List.of(hijama),
                booking.getTreatments());

        verify(customerRepository).save(any(Customer.class));
        verify(bookingRepository).save(any(Booking.class));

        // Kontrollér rækkefølgen af lås, opslag og gem

        InOrder inOrder = inOrder(
                workingDayRepository,
                availabilityService,
                bookingRepository
        );

        inOrder.verify(workingDayRepository)
                .findByDayOfWeekForUpdate(date.getDayOfWeek());

        inOrder.verify(availabilityService)
                .getAvailableTimes(date, 60);

        inOrder.verify(bookingRepository)
                .save(any(Booking.class));
    }

    @Test
    void cannotBookUnavailableTime() {

        LocalDate date = LocalDate.now().plusDays(1);
        LocalTime time = LocalTime.of(10, 0);

        Treatment hijama = mock(Treatment.class);

        when(hijama.getDurationMinutes()).thenReturn(60);

        doReturn(List.of(hijama))
                .when(treatmentProvider)
                .getSelectedTreatments(List.of(1L));

        when(treatmentRepository.findAllById(List.of(1L)))
                .thenReturn(List.of(hijama));

        when(workingDayRepository.findByDayOfWeekForUpdate(
                date.getDayOfWeek()))
                .thenReturn(Optional.of(mock(WorkingDay.class)));

        when(availabilityService.getAvailableTimes(date, 60))
                .thenReturn(List.of());

        BookingRequest request = new BookingRequest(
                "Test Kunde",
                "12345678",
                "test@example.com"
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.createBooking(
                        List.of(1L), date, time, request)
        );

        assertEquals(
                "Det valgte tidspunkt er ikke længere ledigt.",
                exception.getMessage()
        );

        verifyNoInteractions(customerRepository);
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void cannotBookWithoutName() {

        BookingRequest request = new BookingRequest(
                "",
                "12345678",
                "test@example.com"
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.createBooking(
                        List.of(1L),
                        LocalDate.now().plusDays(1),
                        LocalTime.of(10, 0),
                        request)
        );

        assertEquals("Du skal indtaste dit navn.",
                exception.getMessage());

        verifyNoInteractions(customerRepository);
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void cannotBookWithInvalidPhoneNumber() {

        BookingRequest request = new BookingRequest(
                "Test Kunde",
                "123",
                "test@example.com"
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.createBooking(
                        List.of(1L),
                        LocalDate.now().plusDays(1),
                        LocalTime.of(10, 0),
                        request)
        );

        assertEquals(
                "Du skal indtaste et gyldigt telefonnummer.",
                exception.getMessage()
        );

        verifyNoInteractions(customerRepository);
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void cannotBookWithInvalidEmail() {

        BookingRequest request = new BookingRequest(
                "Test Kunde",
                "12345678",
                "ugyldig-email"
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.createBooking(
                        List.of(1L),
                        LocalDate.now().plusDays(1),
                        LocalTime.of(10, 0),
                        request)
        );

        assertEquals(
                "Du skal indtaste en gyldig e-mail.",
                exception.getMessage()
        );

        verifyNoInteractions(customerRepository);
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void cannotBookInThePast() {

        BookingRequest request = new BookingRequest(
                "Test Kunde",
                "12345678",
                "test@example.com"
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.createBooking(
                        List.of(1L),
                        LocalDate.now().minusDays(1),
                        LocalTime.of(10, 0),
                        request)
        );

        assertEquals(
                "Datoen er uden for bookingperioden.",
                exception.getMessage()
        );

        verifyNoInteractions(workingDayRepository);
        verifyNoInteractions(customerRepository);
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void cannotBookOutsideBookingPeriod() {

        BookingRequest request = new BookingRequest(
                "Test Kunde",
                "12345678",
                "test@example.com"
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.createBooking(
                        List.of(1L),
                        LocalDate.now().plusDays(30),
                        LocalTime.of(10, 0),
                        request)
        );

        assertEquals(
                "Datoen er uden for bookingperioden.",
                exception.getMessage()
        );

        verifyNoInteractions(workingDayRepository);
        verifyNoInteractions(customerRepository);
        verifyNoInteractions(bookingRepository);
    }
}